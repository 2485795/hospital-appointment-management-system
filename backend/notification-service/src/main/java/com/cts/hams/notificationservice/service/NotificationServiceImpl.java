package com.cts.hams.notificationservice.service;

import com.cts.hams.notificationservice.client.ProfileClient;
import com.cts.hams.notificationservice.dto.*;
import com.cts.hams.notificationservice.entity.Notification;
import com.cts.hams.notificationservice.exception.NotificationNotFoundException;
import com.cts.hams.notificationservice.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

@Service
@Slf4j
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;
    private final EmailService           emailService;
    private final ProfileClient          profileClient;

    /** Injected from application.properties — controls whether emails are dispatched. */
    @Value("${app.email.enabled:false}")
    private boolean emailEnabled;

    @Override
    @Transactional
    public NotificationResponseDTO createNotification(NotificationRequestDTO req) {
        boolean hasPatientName = req.getPatientName() != null && !req.getPatientName().isBlank();
        boolean hasDoctorName  = req.getDoctorName()  != null && !req.getDoctorName().isBlank();

        PatientDTO patient;
        DoctorDTO  doctor;

        boolean hasPatientEmail = req.getPatientEmail() != null && !req.getPatientEmail().isBlank();
        boolean hasDoctorEmail  = req.getDoctorEmail()  != null && !req.getDoctorEmail().isBlank();

        if (hasPatientName && hasDoctorName && hasPatientEmail && hasDoctorEmail) {
            // All data supplied by the caller — skip profile-service entirely.
            // Zero WARN logs, zero round-trips, emails always delivered.
            patient = PatientDTO.builder()
                    .patientId(req.getPatientId())
                    .name(req.getPatientName())
                    .email(req.getPatientEmail())
                    .build();
            doctor  = DoctorDTO.builder()
                    .doctorId(req.getDoctorId())
                    .name(req.getDoctorName())
                    .email(req.getDoctorEmail())
                    .build();
        } else {
            // Fall through to profile-service lookup for any missing data.
            patient = safeLookupPatient(req.getPatientId());
            doctor  = safeLookupDoctor(req.getDoctorId());

            if (hasPatientName)  patient.setName(req.getPatientName());
            if (hasDoctorName)   doctor.setName(req.getDoctorName());
            if (hasPatientEmail) patient.setEmail(req.getPatientEmail());
            if (hasDoctorEmail)  doctor.setEmail(req.getDoctorEmail());
        }

        String message = buildMessage(req, patient.getName(), doctor.getName());

        Notification saved = notificationRepository.save(
                NotificationMapper.toEntity(req, message));
        log.info("AUDIT notification-create | id={} type={} patientId={} patient='{}' doctor='{}'",
                saved.getNotificationId(), req.getType(), req.getPatientId(),
                patient.getName(), doctor.getName());

        sendEmails(req, patient, doctor);
        return NotificationMapper.toResponseDTO(saved);
    }

    private PatientDTO safeLookupPatient(Long id) {
        try { return profileClient.getPatientById(id); }
        catch (Exception e) {
            log.warn("Patient lookup failed for id={} — using fallback. {}", id, e.getMessage());
            PatientDTO p = new PatientDTO();
            p.setName("Patient");
            return p;
        }
    }

    private DoctorDTO safeLookupDoctor(Long id) {
        try { return profileClient.getDoctorById(id); }
        catch (Exception e) {
            log.warn("Doctor lookup failed for id={} — using fallback. {}", id, e.getMessage());
            DoctorDTO d = new DoctorDTO();
            d.setName("Doctor");
            return d;
        }
    }

    private String buildMessage(NotificationRequestDTO req,
                                String patientName, String doctorName) {
        String time = to12h(req.getAppointmentTime());
        return switch (req.getType()) {
            case "APPOINTMENT_BOOKED"    ->
                "Appointment confirmed for " + patientName
                    + " with Dr. " + doctorName
                    + " on " + req.getAppointmentDate()
                    + " at " + time;
            case "APPOINTMENT_CANCELLED" ->
                "Appointment for " + patientName
                    + " with Dr. " + doctorName
                    + " on " + req.getAppointmentDate() + " is cancelled";
            case "APPOINTMENT_REMINDER"  ->
                "Reminder: Appointment for " + patientName
                    + " with Dr. " + doctorName
                    + " on " + req.getAppointmentDate()
                    + " at " + time;
            case "RESCHEDULE_ALERT"      ->
                "Appointment for " + patientName
                    + " rescheduled to " + req.getAppointmentDate()
                    + " at " + time;
            default -> "New notification for " + patientName;
        };
    }

    /**
     * Converts a 24-hour time string (e.g. "09:30" or "14:05") to
     * 12-hour AM/PM format (e.g. "9:30 AM" or "2:05 PM").
     * Returns the original string unchanged if it cannot be parsed.
     */
    private String to12h(String time) {
        if (time == null || time.isBlank()) return "";
        try {
            LocalTime lt = LocalTime.parse(time.trim(),
                    DateTimeFormatter.ofPattern("H:mm"));
            return lt.format(DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH));
        } catch (Exception e) {
            return time; // fallback — return as-is
        }
    }

    private void sendEmails(NotificationRequestDTO req,
                            PatientDTO patient, DoctorDTO doctor) {
        try {
            String subject = emailService.getSubject(req.getType());
            if ("PATIENT".equals(req.getRecipientType())
                    || "BOTH".equals(req.getRecipientType())) {
                emailService.sendEmail(patient.getEmail(), subject,
                        emailService.buildPatientEmailBody(
                                patient.getName(), doctor.getName(),
                                req.getType(), req.getAppointmentDate(),
                                req.getAppointmentTime(), req.getRoomNo()));
            }
            if ("DOCTOR".equals(req.getRecipientType())
                    || "BOTH".equals(req.getRecipientType())) {
                emailService.sendEmail(doctor.getEmail(), subject,
                        emailService.buildDoctorEmailBody(
                                doctor.getName(), patient.getName(),
                                req.getType(), req.getAppointmentDate(),
                                req.getAppointmentTime()));
            }
        } catch (Exception e) {
            log.error("Email dispatch failed | type={}", req.getType(), e);
        }
    }

    // ─── Patient ───

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponseDTO> getNotificationsByPatient(Long patientId, Pageable pageable) {
        return notificationRepository.findByPatientId(patientId, pageable)
                .map(NotificationMapper::toResponseDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.List<NotificationResponseDTO> getUnreadNotifications(Long patientId) {
        return notificationRepository.findByPatientIdAndStatus(patientId, "UNREAD")
                .stream().map(NotificationMapper::toResponseDTO).toList();
    }

    @Override
    public Long getUnreadCount(Long patientId) {
        return notificationRepository.countByPatientIdAndStatus(patientId, "UNREAD");
    }

    @Override
    @Transactional
    public int markAllAsRead(Long patientId) {
        int updated = notificationRepository.markAllReadForPatient(patientId);
        log.info("AUDIT mark-all-read patient={} count={}", patientId, updated);
        return updated;
    }

    // ─── Doctor ───

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponseDTO> getNotificationsByDoctor(Long doctorId, Pageable pageable) {
        return notificationRepository.findByDoctorId(doctorId, pageable)
                .map(NotificationMapper::toResponseDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.List<NotificationResponseDTO> getUnreadNotificationsForDoctor(Long doctorId) {
        return notificationRepository.findByDoctorIdAndStatus(doctorId, "UNREAD")
                .stream().map(NotificationMapper::toResponseDTO).toList();
    }

    @Override
    public Long getUnreadCountForDoctor(Long doctorId) {
        return notificationRepository.countByDoctorIdAndStatus(doctorId, "UNREAD");
    }

    @Override
    @Transactional
    public int markAllAsReadForDoctor(Long doctorId) {
        int updated = notificationRepository.markAllReadForDoctor(doctorId);
        log.info("AUDIT mark-all-read doctor={} count={}", doctorId, updated);
        return updated;
    }

    // ─── Common ───

    @Override
    @Transactional
    public NotificationResponseDTO markAsRead(Long notificationId) {
        Notification n = notificationRepository.findById(notificationId)
                .orElseThrow(() -> new NotificationNotFoundException(notificationId));
        n.setStatus("READ");
        return NotificationMapper.toResponseDTO(notificationRepository.save(n));
    }

    @Override
    @Transactional
    public void deleteNotification(Long notificationId) {
        if (!notificationRepository.existsById(notificationId)) {
            throw new NotificationNotFoundException(notificationId);
        }
        notificationRepository.deleteById(notificationId);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<NotificationResponseDTO> getAllNotifications(Pageable pageable) {
        return notificationRepository.findAll(pageable)
                .map(NotificationMapper::toResponseDTO);
    }

    @Override
    @Transactional(readOnly = true)
    public long countAllUnread() {
        return notificationRepository.countByStatus("UNREAD");
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.List<NotificationResponseDTO> findByAnyId(java.util.List<Long> ids) {
        java.util.Set<Long> set = new java.util.HashSet<>(ids);
        return notificationRepository.findAll().stream()
                .filter(n -> (n.getPatientId() != null && set.contains(n.getPatientId()))
                          || (n.getDoctorId()  != null && set.contains(n.getDoctorId())))
                .sorted((a, b) -> b.getTimestamp().compareTo(a.getTimestamp()))
                .map(NotificationMapper::toResponseDTO)
                .toList();
    }
}
