package com.cts.hams.as.exception;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Standard error response structure")
public class ErrorResponse {

	@Schema(description = "HTTP status code", example = "404")
	private int status;

	@Schema(description = "Error message", example = "Appointment not found with ID: 1")
	private String error;

	@Schema(description = "Request path", example = "/api/appointments/1")
	private String path;

	@Schema(description = "Timestamp of error")
	private LocalDateTime timestamp;
}