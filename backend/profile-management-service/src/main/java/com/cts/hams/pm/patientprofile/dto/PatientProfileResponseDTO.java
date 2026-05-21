package com.cts.hams.pm.patientprofile.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class PatientProfileResponseDTO {

    private Integer patientId;
    private Integer userId;
    private String name;
    private String bloodGroup;
    private Integer age;
    private LocalDate dateOfBirth;
    private String contactDetails;

    private String email;

    private Boolean isActive;

    private LocalDateTime createdAt;
}