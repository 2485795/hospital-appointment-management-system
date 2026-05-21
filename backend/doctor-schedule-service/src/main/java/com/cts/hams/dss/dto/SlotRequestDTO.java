package com.cts.hams.dss.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Schema(description = "Single slot creation request") // ✅ Swagger
public class SlotRequestDTO {

    @NotNull
    @Schema(example = "101")
    private Long doctorId;

    @NotNull
    @FutureOrPresent
    @Schema(example = "2026-05-01")
    private LocalDate date;

    @NotNull
    @Schema(example = "09:30")
    private LocalTime startTime;
}