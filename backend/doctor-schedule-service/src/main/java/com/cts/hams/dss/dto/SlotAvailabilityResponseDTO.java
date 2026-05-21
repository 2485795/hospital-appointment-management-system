package com.cts.hams.dss.dto;

import lombok.Getter;

@Getter
public class SlotAvailabilityResponseDTO {

    private Long slotId;
    private boolean available;

    public SlotAvailabilityResponseDTO(Long slotId, boolean available) {
        this.slotId = slotId;
        this.available = available;
    }

}