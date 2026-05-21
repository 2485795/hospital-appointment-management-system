package com.cts.hams.as.client;

import com.cts.hams.as.dto.SlotAvailabilityDTO;
import com.cts.hams.as.dto.SlotResponseDTO;
import com.cts.hams.as.exception.SlotUnavailableException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/**
 * Circuit-breaker fallback when doctor-schedule-service is unreachable.
 * We deliberately fail closed: if we can't talk to the slot service we
 * don't pretend the slot is available — that would let two patients book
 * the same slot.
 */
@Component
public class SlotClientFallback implements SlotClient {

    private static final Logger log = LoggerFactory.getLogger(SlotClientFallback.class);

    @Override
    public SlotAvailabilityDTO checkAvailability(Long slotId) {
        log.error("doctor-schedule-service unreachable | slotId={}", slotId);
        throw new SlotUnavailableException(
                "Slot service is temporarily unavailable. Please try again later.");
    }

    @Override
    public SlotResponseDTO holdSlot(Long slotId) {
        log.error("Hold failed (slot service down) | slotId={}", slotId);
        throw new SlotUnavailableException(
                "Could not hold slot — service unavailable. Please retry.");
    }

    @Override
    public SlotResponseDTO bookSlot(Long slotId) {
        log.error("Book failed (slot service down) | slotId={}", slotId);
        throw new SlotUnavailableException(
                "Could not finalize booking. Please retry.");
    }

    @Override
    public SlotResponseDTO cancelSlot(Long slotId) {
        log.error("Cancel failed (slot service down) | slotId={}", slotId);
        // Don't propagate to caller — cancellation is best-effort cleanup.
        return null;
    }
}
