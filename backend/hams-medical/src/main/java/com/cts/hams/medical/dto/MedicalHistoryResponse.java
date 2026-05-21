package com.cts.hams.medical.dto;

import lombok.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MedicalHistoryResponse {

    private Integer historyId;
    private Integer patientId;
    private Integer doctorId;
    private Integer appointmentId;
    private String symptoms;
    private String diagnosis;
    private String notes;
    private LocalDate followUpDate;
    private LocalDate dateOfVisit;
    private LocalDateTime createdAt;
    private List<MedicalDocumentResponse> documents;
}
