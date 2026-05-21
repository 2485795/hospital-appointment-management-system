package com.cts.hams.notificationservice.exception;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.*;
import java.time.LocalDateTime;

// Standard error response returned for all exceptions
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
@Schema(description = "Error response structure")
public class ErrorResponse {
    private int           statusCode;
    private String        message;
    private LocalDateTime timestamp;
    private String        path;
}