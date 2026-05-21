package com.cts.hams.dss.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

@Entity
@Table(
        name = "slots",
        uniqueConstraints = {
                @UniqueConstraint(columnNames = {"doctor_id", "slot_date", "start_time"})
        },
        indexes = {
                @Index(name = "idx_slot_doctor_date_status",
                       columnList = "doctor_id, slot_date, status"),
                @Index(name = "idx_slot_status", columnList = "status"),
                @Index(name = "idx_slot_held_patient", columnList = "held_by_patient_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Slot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "slot_id")
    private Long slotId;

    @NotNull
    @Column(name = "doctor_id", nullable = false)
    private Long doctorId;

    @NotNull
    @FutureOrPresent(message = "Slot date must be today or in the future")
    @Column(name = "slot_date", nullable = false)
    private LocalDate slotDate;

    @NotNull
    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "status", length = 20, nullable = false)
    private SlotStatus status;

    /* ===== TEMP HOLD FIELDS ===== */

    @Column(name = "held_by_patient_id")
    private Long heldByPatientId;

    @Column(name = "hold_until")
    private LocalDateTime holdUntil;

    /* ===== AUDIT ===== */

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /* ===== OPTIMISTIC LOCKING — prevents the double-booking race ===== */

    @Version
    @Column(name = "version")
    private Long version;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
        if (this.status == null) {
            this.status = SlotStatus.AVAILABLE;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    @Transient
    public LocalTime getEndTime() {
        return startTime.plusMinutes(30);
    }

    @Transient
    public LocalTime getNextSlotStartTime() {
        return startTime.plusMinutes(40);
    }
}
