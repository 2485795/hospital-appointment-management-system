package com.cts.hams.pm.doctorprofile.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class DoctorProfileResponseDTO {

    private Integer doctorId;
    private Integer userId;
    private Integer specialisationId;
    private String qualificationLevel;
    private String name;
    private Integer experience;
    private String phoneNumber;
    private String email;
    private String roomNumber;
    private Boolean isEmployed;
    private LocalDate employmentEndDate;
    private LocalDateTime createdAt;
}