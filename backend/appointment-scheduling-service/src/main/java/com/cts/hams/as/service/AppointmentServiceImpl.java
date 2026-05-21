package com.cts.hams.as.service;

import com.cts.hams.as.client.NotificationClient;
import com.cts.hams.as.client.ProfileClient;
import com.cts.hams.as.client.SlotClient;
import com.cts.hams.as.dto.AppointmentRequestDTO;
import com.cts.hams.as.dto.AppointmentResponseDTO;
import com.cts.hams.as.dto.NotificationRequestDTO;
import com.cts.hams.as.entity.Appointment;
import com.cts.hams.as.enums.AppointmentStatus;
import com.cts.hams.as.exception.AppointmentNotFoundException;
import com.cts.hams.as.exception.SlotUnavailableException;
import com.cts.hams.as.repository.AppointmentRepository;
import com.cts.hams.security.GatewayHmacSigner;
import com.cts.hams.security.SecurityUtils;
import feign.FeignException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.time.LocalTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class AppointmentServiceImpl implements AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final SlotClient slotClient;
    private final NotificationClient notificationClient;
    private final ProfileClient profileClient;

    /**
     * Hold-then-book saga. Failures unwind the slot state so the booking
     * never leaves the system in a half-committed state.
     */
    @Override
    @Transactional
    public AppointmentResponseDTO bookAppointment(AppointmentRequestDTO requestDTO) {
        // Patient identity ALWAYS comes from the JWT, never the request body.
        Integer patientId = SecurityUtils.currentUserId();

        // Reject duplicate booking for the same slot
        if (appointmentRepository.existsBySlotIdAndStatus(
                requestDTO.getSlotId(), AppointmentStatus.SCHEDULED)) {
            throw new SlotUnavailableException("This slot is already booked");
        }

        // Step 1: hold the slot in doctor-schedule-service. This atomically
        // transitions the slot from AVAILABLE → HELD; concurrent calls fail.
        try {
            slotClient.holdSlot(requestDTO.getSlotId().longValue());
        } catch (FeignException ex) {
            log.warn("Hold failed | slotId={} reason={}",
                    requestDTO.getSlotId(), ex.getMessage());
            throw new SlotUnavailableException("Slot is no longer available");
        }

        // Capture patient email from the gateway identity header — it is always present
        // because the gateway signs it into every authenticated request.  Storing it now
        // means notification-service never needs to call profile-management-service.
        String patientEmail = extractCurrentUserEmail();

        // Capture doctor email from the profile service (best-effort — null if service is down).
        String doctorEmail = fetchDoctorEmail(requestDTO.getDoctorId());

        Appointment saved;
        try {
            // Step 2: persist appointment locally
            saved = appointmentRepository.save(Appointment.builder()
                    .patientId(patientId)
                    .patientName(requestDTO.getPatientName())
                    .doctorId(requestDTO.getDoctorId())
                    .doctorName(requestDTO.getDoctorName())
                    .department(requestDTO.getDepartment())
                    .slotId(requestDTO.getSlotId())
                    .slotTime(requestDTO.getSlotTime())
                    .appointmentDate(requestDTO.getAppointmentDate())
                    .status(AppointmentStatus.SCHEDULED)
                    .patientEmail(patientEmail)
                    .doctorEmail(doctorEmail)
                    .build());

            // Step 3: confirm the slot booking
            slotClient.bookSlot(requestDTO.getSlotId().longValue());
        } catch (RuntimeException ex) {
            log.error("Booking saga failed, releasing slot | slotId={}",
                    requestDTO.getSlotId(), ex);
            safeReleaseSlot(requestDTO.getSlotId().longValue());
            throw ex;
        }

        log.info("AUDIT appt-book | apptId={} patientId={} slotId={}",
                saved.getAppointmentId(), patientId, saved.getSlotId());

        // Step 4: notification (best-effort, falls back if service is down)
        sendNotificationSafely(saved, "BOOKED");

        return mapToResponseDTO(saved,
                "Appointment booked successfully with Dr. " + saved.getDoctorName());
    }

    @Override
    @Transactional
    public AppointmentResponseDTO rescheduleAppointment(Integer appointmentId, Integer newSlotId) {
        Appointment appointment = getAppointmentOrThrow(appointmentId);
        assertOwnerOrAdmin(appointment.getPatientId());

        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new IllegalStateException("Cannot reschedule a cancelled appointment");
        }

        Integer oldSlotId = appointment.getSlotId();

        // Hold the new slot first
        try {
            slotClient.holdSlot(newSlotId.longValue());
        } catch (FeignException ex) {
            throw new SlotUnavailableException("New slot is not available");
        }

        try {
            appointment.setSlotId(newSlotId);
            appointment.setStatus(AppointmentStatus.SCHEDULED);
            appointment = appointmentRepository.save(appointment);
            slotClient.bookSlot(newSlotId.longValue());
        } catch (RuntimeException ex) {
            safeReleaseSlot(newSlotId.longValue());
            throw ex;
        }

        // Release the old slot (best-effort)
        safeReleaseSlot(oldSlotId.longValue());

        log.info("AUDIT appt-reschedule | apptId={} oldSlot={} newSlot={}",
                appointmentId, oldSlotId, newSlotId);
        sendNotificationSafely(appointment, "RESCHEDULED");
        return mapToResponseDTO(appointment, "Appointment rescheduled successfully");
    }

    @Override
    @Transactional
    public AppointmentResponseDTO cancelAppointment(Integer appointmentId) {
        Appointment appointment = getAppointmentOrThrow(appointmentId);
        assertOwnerOrAdmin(appointment.getPatientId());

        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new IllegalStateException("Appointment is already cancelled");
        }
        if (appointment.getStatus() == AppointmentStatus.COMPLETED) {
            throw new IllegalStateException("Cannot cancel a completed appointment");
        }

        // Block cancellation if the appointment time has already passed
        try {
            String[] parts = appointment.getSlotTime().split(":");
            LocalTime slotTime = LocalTime.of(
                    Integer.parseInt(parts[0]), Integer.parseInt(parts[1]));
            LocalDateTime apptDateTime = LocalDateTime.of(
                    appointment.getAppointmentDate(), slotTime);
            if (apptDateTime.isBefore(LocalDateTime.now())) {
                throw new IllegalStateException(
                        "Cannot cancel an appointment whose time has already passed");
            }
        } catch (IllegalStateException ex) {
            throw ex;  // re-throw our own validation errors
        } catch (Exception ex) {
            log.warn("Could not parse slot time '{}' for apptId={} — skipping time check",
                    appointment.getSlotTime(), appointmentId);
        }

        appointment.setStatus(AppointmentStatus.CANCELLED);
        Appointment updated = appointmentRepository.save(appointment);
        safeReleaseSlot(appointment.getSlotId().longValue());

        log.info("AUDIT appt-cancel | apptId={}", appointmentId);
        sendNotificationSafely(updated, "CANCELLED");
        return mapToResponseDTO(updated, "Appointment cancelled successfully");
    }

    @Override
    @Transactional(readOnly = true)
    public AppointmentResponseDTO getAppointmentById(Integer appointmentId) {
        Appointment a = getAppointmentOrThrow(appointmentId);
        // Patient must own; doctors can view any of their patients';
        // admins can view all.
        if (SecurityUtils.isPatient()) {
            assertOwnerOrAdmin(a.getPatientId());
        } else if (SecurityUtils.isDoctor()
                && !a.getDoctorId().equals(SecurityUtils.currentUserIdOrNull())
                && !SecurityUtils.isAdmin()) {
            throw new AccessDeniedException("Not your appointment");
        }
        return mapToResponseDTO(a, null);
    }

    @Override
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<AppointmentResponseDTO>
                getAppointmentsByPatient(Integer patientId, Pageable pageable) {
        if (SecurityUtils.isPatient()) {
            assertOwnerOrAdmin(patientId);
        }
        Page<Appointment> page = appointmentRepository.findByPatientId(patientId, pageable);
        return page.map(a -> mapToResponseDTO(a, null));
    }

    @Override
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<AppointmentResponseDTO>
                getAppointmentsByDoctor(Integer doctorId, Pageable pageable) {
        if (SecurityUtils.isDoctor()) {
            SecurityUtils.assertDoctorSelfOrAdmin(doctorId);
        }
        return appointmentRepository.findByDoctorId(doctorId, pageable)
                .map(a -> mapToResponseDTO(a, null));
    }

    @Override
    @Transactional
    public AppointmentResponseDTO completeAppointment(Integer appointmentId) {
        Appointment appointment = getAppointmentOrThrow(appointmentId);

        // Role guard is already enforced by @PreAuthorize("hasAnyRole('DOCTOR','ADMIN')")
        // on the controller. Note: appointment.doctorId is the doctor-profile PK, which is
        // different from the userId in the JWT — so we rely on the role check rather than
        // an owner-ID comparison here.

        if (appointment.getStatus() == AppointmentStatus.COMPLETED) {
            throw new IllegalStateException("Appointment is already completed");
        }
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new IllegalStateException("Cannot complete a cancelled appointment");
        }

        appointment.setStatus(AppointmentStatus.COMPLETED);
        Appointment updated = appointmentRepository.save(appointment);

        log.info("AUDIT appt-complete | apptId={} doctorId={}",
                appointmentId, appointment.getDoctorId());
        sendNotificationSafely(updated, "COMPLETED");
        return mapToResponseDTO(updated, "Appointment marked as completed");
    }

    // -------------------- helpers --------------------

    private void safeReleaseSlot(Long slotId) {
        try {
            slotClient.cancelSlot(slotId);
        } catch (Exception ex) {
            // Logged; the slot will eventually be reaped by the hold-expiry sweep.
            log.warn("Safe-release failed for slot {} — {}", slotId, ex.getMessage());
        }
    }

    private void assertOwnerOrAdmin(Integer ownerPatientId) {
        if (SecurityUtils.isAdmin()) return;
        if (!ownerPatientId.equals(SecurityUtils.currentUserIdOrNull())) {
            throw new AccessDeniedException("Not your appointment");
        }
    }

    private void sendNotificationSafely(Appointment appointment, String eventType) {
        try {
            String type = switch (eventType) {
                case "CANCELLED"   -> "APPOINTMENT_CANCELLED";
                case "RESCHEDULED" -> "RESCHEDULE_ALERT";
                case "COMPLETED"   -> "APPOINTMENT_COMPLETED";
                default            -> "APPOINTMENT_BOOKED";
            };

            // Fetch room number from doctor profile (best-effort — null if unavailable).
            // Also try to pick up doctor email if it was not stored at booking time.
            String roomNo = null;
            String doctorEmail = appointment.getDoctorEmail();
            try {
                java.util.Map<String, Object> profile =
                        profileClient.getDoctorProfileById(appointment.getDoctorId());
                Object room = profile.get("roomNumber");
                if (room != null && !room.toString().isBlank()) {
                    roomNo = room.toString();
                }
                if (doctorEmail == null) {
                    Object em = profile.get("email");
                    if (em != null && !em.toString().isBlank()) doctorEmail = em.toString();
                }
            } catch (Exception ex) {
                log.debug("Could not fetch doctor profile | doctorId={} | {}",
                        appointment.getDoctorId(), ex.getMessage());
            }

            notificationClient.sendNotification(NotificationRequestDTO.builder()
                    .patientId(appointment.getPatientId().longValue())
                    .doctorId(appointment.getDoctorId().longValue())
                    .type(type)
                    .recipientType("BOTH")
                    .appointmentDate(appointment.getAppointmentDate().toString())
                    .appointmentTime(appointment.getSlotTime())
                    .roomNo(roomNo)
                    .patientName(appointment.getPatientName())
                    .doctorName(appointment.getDoctorName())
                    .patientEmail(appointment.getPatientEmail())
                    .doctorEmail(doctorEmail)
                    .build());
        } catch (Exception e) {
            log.warn("Notification dispatch failed | apptId={} | {}",
                    appointment.getAppointmentId(), e.getMessage());
        }
    }

    /**
     * Reads the patient's email from the gateway-signed identity header that is
     * present on every authenticated request.  This never requires a service call.
     */
    private String extractCurrentUserEmail() {
        try {
            ServletRequestAttributes attrs =
                    (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) return null;
            String email = attrs.getRequest().getHeader(GatewayHmacSigner.HEADER_EMAIL);
            return (email != null && !email.isBlank()) ? email : null;
        } catch (Exception e) {
            log.debug("Could not extract email from identity header: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Fetches the doctor's email from profile-management-service (best-effort).
     * Returns null without throwing if the service is unreachable.
     */
    private String fetchDoctorEmail(Integer doctorId) {
        try {
            java.util.Map<String, Object> profile = profileClient.getDoctorProfileById(doctorId);
            Object em = profile.get("email");
            return (em != null && !em.toString().isBlank()) ? em.toString() : null;
        } catch (Exception e) {
            log.debug("Could not fetch doctor email at booking | doctorId={} | {}", doctorId, e.getMessage());
            return null;
        }
    }

    private Appointment getAppointmentOrThrow(Integer appointmentId) {
        return appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new AppointmentNotFoundException(
                        "Appointment not found"));
    }

    private AppointmentResponseDTO mapToResponseDTO(Appointment a, String message) {
        return AppointmentResponseDTO.builder()
                .appointmentId(a.getAppointmentId())
                .appointmentDate(a.getAppointmentDate())
                .patientId(a.getPatientId())
                .patientName(a.getPatientName())
                .doctorId(a.getDoctorId())
                .doctorName(a.getDoctorName())
                .department(a.getDepartment())
                .slotId(a.getSlotId())
                .slotTime(a.getSlotTime())
                .status(a.getStatus())
                .message(message)
                .build();
    }
}
