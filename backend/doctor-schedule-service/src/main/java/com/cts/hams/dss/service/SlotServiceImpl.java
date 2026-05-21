package com.cts.hams.dss.service;

import com.cts.hams.dss.exception.*;
import com.cts.hams.dss.interfaces.SlotServiceInterface;
import com.cts.hams.dss.model.*;
import com.cts.hams.dss.repository.SlotRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

@Service
public class SlotServiceImpl implements SlotServiceInterface {

    private static final Logger log = LoggerFactory.getLogger(SlotServiceImpl.class);

    private final SlotRepository slotRepository;

    public SlotServiceImpl(SlotRepository slotRepository) {
        this.slotRepository = slotRepository;
    }

    // -------------- Create --------------

    @Override
    @Transactional
    public Slot createSlot(Long doctorId, LocalDate date, LocalTime startTime) {

        if (slotRepository.existsByDoctorIdAndSlotDateAndStartTime(doctorId, date, startTime)) {
            throw new SlotAlreadyExistsException("Slot already exists");
        }
        Slot slot = slotRepository.save(Slot.builder()
                .doctorId(doctorId)
                .slotDate(date)
                .startTime(startTime)
                .status(SlotStatus.AVAILABLE)
                .build());
        log.info("Slot created: slotId={}", slot.getSlotId());
        return slot;
    }

    @Override
    @Transactional
    public List<Slot> createSlots(Long doctorId, LocalDate date, List<LocalTime> startTimes) {
        List<Slot> slotsToSave = startTimes.stream()
                .distinct()
                .filter(time -> !slotRepository
                        .existsByDoctorIdAndSlotDateAndStartTime(doctorId, date, time))
                .map(time -> Slot.builder()
                        .doctorId(doctorId).slotDate(date).startTime(time)
                        .status(SlotStatus.AVAILABLE).build())
                .toList();
        if (slotsToSave.isEmpty()) {
            throw new SlotAlreadyExistsException("All slots already exist");
        }
        return slotRepository.saveAll(slotsToSave);
    }

    // -------------- Read --------------

    @Override
    @Transactional(readOnly = true)
    public List<Slot> getAvailableSlots(Long doctorId, LocalDate date) {
        List<Slot> all = slotRepository.findByDoctorIdAndSlotDateAndStatus(
                doctorId, date, SlotStatus.AVAILABLE);
        // If the date is TODAY, hide times that have already passed so the
        // patient can't accidentally book a slot at 9 AM when it's 3 PM.
        // For future dates, return everything.
        LocalDate today = LocalDate.now();
        if (date.equals(today)) {
            LocalDateTime now = LocalDateTime.now();
            return all.stream()
                    .filter(s -> LocalDateTime.of(s.getSlotDate(), s.getStartTime()).isAfter(now))
                    .toList();
        }
        return all;
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isSlotAvailable(Long slotId) {
        Slot slot = find(slotId);
        if (slot.getStatus() != SlotStatus.AVAILABLE) return false;
        LocalDateTime slotTime = LocalDateTime.of(slot.getSlotDate(), slot.getStartTime());
        return slotTime.isAfter(LocalDateTime.now());
    }

    // -------------- State transitions (locked) --------------

    @Override
    @Transactional
    public Slot blockSlot(Long slotId, Long doctorId) {
        // doctorId is the JWT user id, the slot stores a doctor-profile id —
        // they live in different services. Role-based protection in the
        // controller (@PreAuthorize hasRole('DOCTOR')) is sufficient here.
        Slot slot = lockSlot(slotId);
        slot.setStatus(SlotStatus.BLOCKED);
        slot.setHeldByPatientId(null);
        slot.setHoldUntil(null);
        return slotRepository.save(slot);
    }

    @Override
    @Transactional
    public Slot holdSlot(Long slotId, Long patientId) {
        Slot slot = lockSlot(slotId);

        // Cleanup: an expired hold reverts to AVAILABLE
        if (slot.getStatus() == SlotStatus.HELD
                && slot.getHoldUntil() != null
                && slot.getHoldUntil().isBefore(LocalDateTime.now())) {
            slot.setStatus(SlotStatus.AVAILABLE);
            slot.setHeldByPatientId(null);
            slot.setHoldUntil(null);
        }

        if (slot.getStatus() != SlotStatus.AVAILABLE) {
            throw new InvalidSlotStateException("Slot already in use");
        }

        // Past slots cannot be held
        LocalDateTime slotTime = LocalDateTime.of(slot.getSlotDate(), slot.getStartTime());
        if (!slotTime.isAfter(LocalDateTime.now())) {
            throw new InvalidSlotStateException("Slot time has already passed");
        }

        slot.setStatus(SlotStatus.HELD);
        slot.setHeldByPatientId(patientId);
        slot.setHoldUntil(LocalDateTime.now().plusMinutes(2));

        return slotRepository.save(slot);
    }

    @Override
    @Transactional
    public Slot markSlotAsBooked(Long slotId, Long patientId) {
        Slot slot = lockSlot(slotId);

        if (slot.getStatus() == SlotStatus.BOOKED) {
            throw new InvalidSlotStateException("Slot is already booked");
        }
        if (slot.getStatus() != SlotStatus.HELD) {
            throw new InvalidSlotStateException("Slot is not held");
        }
        if (!patientId.equals(slot.getHeldByPatientId())) {
            throw new UnauthorizedSlotAccessException("Slot held by another patient");
        }
        if (slot.getHoldUntil() != null
                && slot.getHoldUntil().isBefore(LocalDateTime.now())) {
            // hold expired — release back to AVAILABLE so others can book
            slot.setStatus(SlotStatus.AVAILABLE);
            slot.setHeldByPatientId(null);
            slot.setHoldUntil(null);
            slotRepository.save(slot);
            throw new SlotHoldExpiredException("Hold expired");
        }

        slot.setStatus(SlotStatus.BOOKED);
        slot.setHoldUntil(null);
        return slotRepository.save(slot);
    }

    @Override
    @Transactional
    public Slot cancelSlot(Long slotId, Long patientId) {
        Slot slot = lockSlot(slotId);

        if (slot.getStatus() != SlotStatus.HELD && slot.getStatus() != SlotStatus.BOOKED) {
            throw new InvalidSlotStateException(
                    "Slot cannot be cancelled in state: " + slot.getStatus());
        }

        LocalDateTime slotTime = LocalDateTime.of(slot.getSlotDate(), slot.getStartTime());
        if (!slotTime.isAfter(LocalDateTime.now())) {
            throw new InvalidSlotStateException(
                    "Slot time has already passed, cannot cancel");
        }

        if (slot.getHeldByPatientId() == null
                || !patientId.equals(slot.getHeldByPatientId())) {
            throw new UnauthorizedSlotAccessException(
                    "You are not allowed to cancel this slot");
        }

        slot.setStatus(SlotStatus.AVAILABLE);
        slot.setHeldByPatientId(null);
        slot.setHoldUntil(null);
        return slotRepository.save(slot);
    }

    // -------------- Browse --------------

    @Override
    @Transactional(readOnly = true)
    public List<Slot> getAllAvailableSlots() {
        // Return every AVAILABLE slot regardless of date. The UI dims
        // past times so the patient can still see the schedule exists.
        return slotRepository.findByStatus(SlotStatus.AVAILABLE);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Slot> getAllAvailableSlotsByDoctor(Long doctorId) {
        // Return every AVAILABLE slot for the doctor — the UI marks
        // past times as un-bookable but still shows them, so the patient
        // can see the schedule exists rather than getting a blank page.
        return slotRepository.findByDoctorIdAndStatus(doctorId, SlotStatus.AVAILABLE);
    }

    // -------------- Helpers --------------

    private Slot find(Long slotId) {
        return slotRepository.findById(slotId)
                .orElseThrow(() -> new SlotNotFoundException("Slot not found: " + slotId));
    }

    private Slot lockSlot(Long slotId) {
        return slotRepository.findByIdForUpdate(slotId)
                .orElseThrow(() -> new SlotNotFoundException("Slot not found: " + slotId));
    }
}
