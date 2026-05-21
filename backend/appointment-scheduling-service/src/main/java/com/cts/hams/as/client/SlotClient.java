package com.cts.hams.as.client;

import com.cts.hams.as.dto.SlotAvailabilityDTO;
import com.cts.hams.as.dto.SlotResponseDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;

@FeignClient(name = "doctor-schedule-service", fallback = SlotClientFallback.class)
public interface SlotClient {

    @GetMapping("/api/slots/{slotId}/availability")
    SlotAvailabilityDTO checkAvailability(@PathVariable("slotId") Long slotId);

    /** Patient context (X-Auth-User-Id) is forwarded by FeignConfig. */
    @PutMapping("/api/slots/{slotId}/hold")
    SlotResponseDTO holdSlot(@PathVariable("slotId") Long slotId);

    @PutMapping("/api/slots/{slotId}/book")
    SlotResponseDTO bookSlot(@PathVariable("slotId") Long slotId);

    @PutMapping("/api/slots/{slotId}/cancel")
    SlotResponseDTO cancelSlot(@PathVariable("slotId") Long slotId);
}
