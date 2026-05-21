package com.cts.hams.as.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class SlotAvailabilityDTO {
	private Long slotId;
	private boolean available;
}
