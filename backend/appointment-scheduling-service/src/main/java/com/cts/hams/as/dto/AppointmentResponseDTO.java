package com.cts.hams.as.dto;

import com.cts.hams.as.enums.AppointmentStatus;
import lombok.*;
import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AppointmentResponseDTO {

	// Auto generated
	private Integer appointmentId;
	private LocalDate appointmentDate;

	// From request
	private Integer patientId;
	private String patientName;
	private Integer doctorId;
	private String doctorName;
	private String department;
	private Integer slotId;
	private String slotTime;

	// Status
	private AppointmentStatus status;

	// Confirmation message
	private String message;
}