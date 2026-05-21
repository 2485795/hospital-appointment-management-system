package com.cts.hams.medical.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;
import java.time.LocalDate;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MedicalHistoryRequest {

    @NotNull(message = "PatientID is required")
    private Integer patientId;

    @NotNull(message = "DoctorID is required")
    private Integer doctorId;

    private Integer appointmentId;
    private String symptoms;
    private String diagnosis;
    private String notes;
    private LocalDate followUpDate;

    @NotNull(message = "Date of visit is required")
    private LocalDate dateOfVisit;
}
