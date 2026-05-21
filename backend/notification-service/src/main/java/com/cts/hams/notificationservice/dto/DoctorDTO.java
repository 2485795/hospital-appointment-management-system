package com.cts.hams.notificationservice.dto;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DoctorDTO {

    private Long doctorId;
    private String name;
    private String email;
}