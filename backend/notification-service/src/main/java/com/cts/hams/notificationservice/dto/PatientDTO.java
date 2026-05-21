package com.cts.hams.notificationservice.dto;

import lombok.*;

// Represents patient data fetched from Patient Service via Feign
// Only name and email are needed for sending notification
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class PatientDTO {

    private Long   patientId;

    // Used in email greeting — "Dear Harish"
    private String name;

    // Used to send notification email to patient
    private String email;
}