package com.cts.hams.dss.dto;

import com.cts.hams.dss.model.Slot;
import com.cts.hams.dss.model.SlotStatus;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalTime;

@Data
@Schema(description = "Slot response payload") // ✅ Swagger
public class SlotResponseDTO {

    @Schema(example = "501")
    private Long slotId;

    @Schema(example = "101")
    private Long doctorId;

    @Schema(example = "2026-05-01")
    private LocalDate date;

    @Schema(example = "09:30")
    private LocalTime startTime;

    @Schema(example = "AVAILABLE")
    private SlotStatus status;

    public SlotResponseDTO() {
    }

    public SlotResponseDTO(Long slotId, Long doctorId,
                           LocalDate date, LocalTime startTime,
                           SlotStatus status) {
        this.slotId = slotId;
        this.doctorId = doctorId;
        this.date = date;
        this.startTime = startTime;
        this.status = status;
    }

    public static SlotResponseDTO from(Slot slot) {
        return new SlotResponseDTO(
                slot.getSlotId(),
                slot.getDoctorId(),
                slot.getSlotDate(),
                slot.getStartTime(),
                slot.getStatus()
        );
    }
}
