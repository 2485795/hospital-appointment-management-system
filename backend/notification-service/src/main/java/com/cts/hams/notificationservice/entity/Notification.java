package com.cts.hams.notificationservice.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notification")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "notificationid")
    private Long notificationId;

    // Plain column — patientId from Patient Service
    // No FK because microservices use separate databases
    @Column(name = "patientid", nullable = false)
    private Long patientId;

    // Plain column — doctorId from Doctor Service
    @Column(name = "doctorid", nullable = false)
    private Long doctorId;

    // PATIENT | DOCTOR | BOTH
    @Column(name = "recipienttype", nullable = false)
    private String recipientType;

    // Notification message stored in DB
    @Column(name = "message", nullable = false, length = 500)
    private String message;

    // APPOINTMENT_BOOKED | APPOINTMENT_CANCELLED
    // APPOINTMENT_REMINDER | RESCHEDULE_ALERT
    @Column(name = "type", nullable = false)
    private String type;

    // UNREAD by default — changes to READ when viewed
    @Column(name = "status", nullable = false)
    private String status;

    @Column(name = "timestamp")
    private LocalDateTime timestamp;
}