package com.cts.hams.dss.repository;

import com.cts.hams.dss.model.Slot;
import com.cts.hams.dss.model.SlotStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface SlotRepository extends JpaRepository<Slot, Long> {

    List<Slot> findByDoctorIdAndSlotDateAndStatus(Long doctorId, LocalDate slotDate, SlotStatus status);

    boolean existsByDoctorIdAndSlotDateAndStartTime(Long doctorId, LocalDate slotDate, LocalTime startTime);

    List<Slot> findByStatus(SlotStatus status);

    List<Slot> findByDoctorIdAndStatus(Long doctorId, SlotStatus status);

    /**
     * Pessimistic write lock — used during hold/book/cancel to serialize
     * concurrent state transitions and prevent double-booking even on
     * databases where optimistic-locking retries would be expensive.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM Slot s WHERE s.slotId = :slotId")
    Optional<Slot> findByIdForUpdate(@Param("slotId") Long slotId);
}
