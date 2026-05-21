package com.cts.hams.notificationservice.dto;

import com.cts.hams.notificationservice.entity.Notification;
import java.time.LocalDateTime;

// Converts between RequestDTO and Entity, and Entity to ResponseDTO
// Keeps controller and service layer clean from conversion logic
public class NotificationMapper {

    // Converts incoming RequestDTO to Notification entity
    // message is built in service after fetching patient and doctor names
    public static Notification toEntity(NotificationRequestDTO dto,
                                         String message) {
        return Notification.builder()
                .patientId(dto.getPatientId())
                .doctorId(dto.getDoctorId())
                .recipientType(dto.getRecipientType())
                .message(message)
                .type(dto.getType())
                .status("UNREAD")           // every new notification starts as UNREAD
                .timestamp(LocalDateTime.now())
                .build();
    }

    // Converts saved Notification entity to ResponseDTO for API response
    public static NotificationResponseDTO toResponseDTO(Notification n) {
        return NotificationResponseDTO.builder()
                .notificationId(n.getNotificationId())
                .patientId(n.getPatientId())
                .doctorId(n.getDoctorId())
                .recipientType(n.getRecipientType())
                .message(n.getMessage())
                .type(n.getType())
                .status(n.getStatus())
                .timestamp(n.getTimestamp())
                .build();
    }
}