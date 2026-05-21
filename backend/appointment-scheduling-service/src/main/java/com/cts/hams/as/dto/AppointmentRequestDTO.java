package com.cts.hams.as.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

import java.time.LocalDate;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AppointmentRequestDTO {

	@NotNull(message = "Patient ID is required")
	private Integer patientId;

	@NotBlank(message = "Patient name is required")
	private String patientName;

	@NotNull(message = "Doctor ID is required")
	private Integer doctorId;

	@NotBlank(message = "Doctor name is required")
	private String doctorName;

	@NotBlank(message = "Department is required")
	private String department;

	@NotNull(message = "Appointment date is required")
	private LocalDate appointmentDate;

	@NotNull(message = "Slot ID is required")
	private Integer slotId;

	@NotBlank(message = "Slot time is required")
	private String slotTime;
}
