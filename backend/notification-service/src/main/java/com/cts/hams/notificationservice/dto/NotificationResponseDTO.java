package com.cts.hams.notificationservice.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.time.LocalDateTime;

// Response DTO returned after a notification is created or fetched
// Frontend uses this to display notification list and unread count
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Notification response returned by the API")
public class NotificationResponseDTO {

    @Schema(description = "Unique notification ID", example = "1")
    private Long notificationId;

    @Schema(description = "Patient ID", example = "101")
    private Long patientId;

    @Schema(description = "Doctor ID", example = "55")
    private Long doctorId;

    @Schema(description = "Recipient type", example = "BOTH")
    private String recipientType;

    @Schema(description = "Notification message")
    private String message;

    @Schema(description = "Notification type", example = "APPOINTMENT_BOOKED")
    private String type;

    @Schema(description = "Status", example = "UNREAD")
    private String status;

    @Schema(description = "Timestamp of notification creation")
    private LocalDateTime timestamp;
}