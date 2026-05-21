package com.cts.hams.dss.interfaces;

import com.cts.hams.dss.model.Slot;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface SlotServiceInterface {

    Slot createSlot(Long doctorId, LocalDate date, LocalTime startTime);

    List<Slot> createSlots(Long doctorId, LocalDate date, List<LocalTime> startTimes);

    List<Slot> getAvailableSlots(Long doctorId, LocalDate date);

    /** Block must verify that the requesting doctorId owns the slot. */
    Slot blockSlot(Long slotId, Long doctorId);

    Slot holdSlot(Long slotId, Long patientId);

    Slot markSlotAsBooked(Long slotId, Long patientId);

    boolean isSlotAvailable(Long slotId);

    Slot cancelSlot(Long slotId, Long patientId);

    List<Slot> getAllAvailableSlots();

    List<Slot> getAllAvailableSlotsByDoctor(Long doctorId);
}
