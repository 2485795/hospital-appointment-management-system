package com.cts.hams.dss.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Data
public class SlotBulkRequestDTO {

    @NotNull
    private Long doctorId;

    @NotNull
    private LocalDate date;

    @NotEmpty
    @JsonFormat(pattern = "HH:mm")
    private List<LocalTime> startTimes;
}