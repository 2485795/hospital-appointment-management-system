package com.cts.hams.notificationservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.*;
import lombok.*;

// Request DTO received from Appointment Service
// Bean Validation annotations ensure data integrity
// Swagger @Schema annotations document each field in Open API
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Request payload to create a notification")
public class NotificationRequestDTO {

    // Used to fetch patient name and email from Patient Service
    @Schema(description = "Patient ID", example = "101")
    @NotNull(message = "Patient ID is required")
    @Positive(message = "Patient ID must be a positive number")
    private Long patientId;

    // Used to fetch doctor name and email from Doctor Service
    @Schema(description = "Doctor ID", example = "55")
    @NotNull(message = "Doctor ID is required")
    @Positive(message = "Doctor ID must be a positive number")
    private Long doctorId;

    // Determines email subject and message content
    @Schema(description = "Notification type",
            example = "APPOINTMENT_BOOKED",
            allowableValues = {"APPOINTMENT_BOOKED", "APPOINTMENT_CANCELLED",
                               "APPOINTMENT_REMINDER", "RESCHEDULE_ALERT"})
    @NotBlank(message = "Type cannot be blank")
    private String type;

    // Determines who gets the email notification
    @Schema(description = "Recipient type",
            example = "BOTH",
            allowableValues = {"PATIENT", "DOCTOR", "BOTH"})
    @NotBlank(message = "Recipient type cannot be blank")
    private String recipientType;

    @Schema(description = "Appointment date", example = "Apr 2, 2026")
    @NotBlank(message = "Appointment date is required")
    private String appointmentDate;

    @Schema(description = "Appointment time", example = "10:00 AM")
    @NotBlank(message = "Appointment time is required")
    private String appointmentTime;

    // Room number shown only in patient email
    // Doctor already knows their room
    @Schema(description = "Room number", example = "Room 4")
    private String roomNo;

    // Optional pre-filled names — when present, profile-management-service
    // is NOT called for the message text, making notifications resilient to
    // profile-service downtime.
    @Schema(description = "Patient display name (optional — falls back to profile lookup)", example = "Harish Kumar")
    private String patientName;

    @Schema(description = "Doctor display name (optional — falls back to profile lookup)", example = "Smith")
    private String doctorName;

    // Optional pre-filled emails — when both are present, profile-management-service
    // is skipped entirely (zero WARN logs, emails always delivered).
    @Schema(description = "Patient email address (optional — falls back to profile lookup)", example = "harish@gmail.com")
    private String patientEmail;

    @Schema(description = "Doctor email address (optional — falls back to profile lookup)", example = "doctor@hospital.org")
    private String doctorEmail;
}