package com.cts.hams.as.entity;

import com.cts.hams.as.enums.AppointmentStatus;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(
    name = "appointment",
    indexes = {
        @Index(name = "idx_appt_patient_status", columnList = "patient_id, status"),
        @Index(name = "idx_appt_doctor_status",  columnList = "doctor_id, status"),
        @Index(name = "idx_appt_slot_status",    columnList = "slot_id, status"),
        @Index(name = "idx_appt_date",           columnList = "appointment_date")
    }
)
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Appointment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "appointment_id")
    private Integer appointmentId;

    @Column(name = "patient_id", nullable = false)
    private Integer patientId;

    @Column(name = "patient_name", nullable = false, length = 100)
    private String patientName;

    @Column(name = "doctor_id", nullable = false)
    private Integer doctorId;

    @Column(name = "doctor_name", nullable = false, length = 100)
    private String doctorName;

    @Column(name = "department", nullable = false, length = 100)
    private String department;

    @Column(name = "slot_id", nullable = false)
    private Integer slotId;

    @Column(name = "slot_time", nullable = false, length = 20)
    private String slotTime;

    @Column(name = "appointment_date", nullable = false)
    private LocalDate appointmentDate;

    /** Patient's login email — captured from the gateway identity header at booking time.
     *  Stored here so notification-service never needs to call profile-management-service. */
    @Column(name = "patient_email", length = 150)
    private String patientEmail;

    /** Doctor's email — fetched best-effort from profile service at booking time. */
    @Column(name = "doctor_email", length = 150)
    private String doctorEmail;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private AppointmentStatus status;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @Version
    @Column(name = "version")
    private Long version;

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }
}
