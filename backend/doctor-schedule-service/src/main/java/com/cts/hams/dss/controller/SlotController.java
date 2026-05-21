package com.cts.hams.dss.controller;

import com.cts.hams.dss.dto.*;
import com.cts.hams.dss.interfaces.SlotServiceInterface;
import com.cts.hams.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/slots")
@Tag(name = "Slot APIs",
     description = "APIs for slot creation, booking, holding and blocking")
@SecurityRequirement(name = "UserIdHeader")
@SecurityRequirement(name = "RoleHeader")
@SecurityRequirement(name = "GatewayHeader")
public class SlotController {

    private static final Logger log = LoggerFactory.getLogger(SlotController.class);

    private final SlotServiceInterface slotService;

    public SlotController(SlotServiceInterface slotService) {
        this.slotService = slotService;
    }

    // ===========================
    // CREATE SINGLE SLOT (DOCTOR)
    // ===========================
    @PreAuthorize("hasRole('DOCTOR')")
    @PostMapping
    @Operation(summary = "Create a slot")
    public ResponseEntity<SlotResponseDTO> createSlot(
            @Valid @RequestBody SlotRequestDTO request) {

        // doctorId here is the doctor-profile id, NOT the user id from the JWT.
        // The role check above guarantees the caller is a doctor; we trust them
        // with the doctorId they pass (UI always passes their own profile id).
        log.info("AUDIT slot-create | doctorId={} date={} time={}",
                request.getDoctorId(), request.getDate(), request.getStartTime());

        SlotResponseDTO response = SlotResponseDTO.from(
                slotService.createSlot(request.getDoctorId(),
                                       request.getDate(),
                                       request.getStartTime()));

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ===========================
    // CREATE BULK SLOTS (DOCTOR)
    // ===========================
    @PreAuthorize("hasRole('DOCTOR')")
    @PostMapping("/bulk")
    @Operation(summary = "Create slots in bulk")
    public ResponseEntity<List<SlotResponseDTO>> createSlots(
            @Valid @RequestBody SlotBulkRequestDTO request) {

        // doctorId here is the profile id (see createSlot above for context).
        log.info("AUDIT slot-bulk-create | doctorId={} date={} count={}",
                request.getDoctorId(), request.getDate(), request.getStartTimes().size());

        List<SlotResponseDTO> response = slotService.createSlots(
                request.getDoctorId(), request.getDate(), request.getStartTimes())
                .stream().map(SlotResponseDTO::from).toList();

        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // ===========================
    // VIEW AVAILABLE SLOTS (PUBLIC, by doctor + date)
    // ===========================
    @GetMapping("/{doctorId}")
    @Operation(summary = "Get available slots for a doctor on a date")
    public ResponseEntity<List<SlotResponseDTO>> getSlots(
            @PathVariable Long doctorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date) {

        List<SlotResponseDTO> slots = slotService.getAvailableSlots(doctorId, date)
                .stream().map(SlotResponseDTO::from).toList();

        return ResponseEntity.ok(slots);
    }

    // ===========================
    // HOLD SLOT (PATIENT)
    // ===========================
    @PreAuthorize("hasRole('PATIENT')")
    @PutMapping("/{slotId}/hold")
    @Operation(summary = "Hold a slot")
    public ResponseEntity<SlotResponseDTO> holdSlot(@PathVariable Long slotId) {
        Long patientId = SecurityUtils.currentUserIdLong();

        log.info("AUDIT slot-hold | slotId={} patientId={}", slotId, patientId);

        return ResponseEntity.ok(SlotResponseDTO.from(
                slotService.holdSlot(slotId, patientId)));
    }

    // ===========================
    // BOOK SLOT (PATIENT)
    // patientId is derived from JWT — clients cannot pass it.
    // ===========================
    @PreAuthorize("hasRole('PATIENT') or hasRole('ADMIN')")
    @PutMapping("/{slotId}/book")
    @Operation(summary = "Book a previously held slot")
    public ResponseEntity<SlotResponseDTO> bookSlot(@PathVariable Long slotId) {
        Long patientId = SecurityUtils.currentUserIdLong();

        log.info("AUDIT slot-book | slotId={} patientId={}", slotId, patientId);

        return ResponseEntity.ok(SlotResponseDTO.from(
                slotService.markSlotAsBooked(slotId, patientId)));
    }

    /**
     * Internal endpoint for the appointment-service to mark a slot booked
     * on behalf of an authenticated patient. The appointment-service is
     * itself behind the gateway, so this still requires a valid signed
     * envelope. We accept patientId as a path variable here so internal
     * service calls don't need to forge an end-user token.
     *
     * Restricted to ADMIN role (the appointment-service propagates the
     * caller's role, so only an admin operating internally can call this
     * directly; in practice the appointment-service uses the patient's
     * own context via /book above).
     */
    @PreAuthorize("hasRole('ADMIN')")
    @PutMapping("/{slotId}/{patientId}/book-internal")
    @Operation(summary = "Internal: mark slot booked for patient")
    public ResponseEntity<SlotResponseDTO> bookSlotInternal(
            @PathVariable Long slotId, @PathVariable Long patientId) {
        log.info("AUDIT slot-book-internal | slotId={} patientId={}", slotId, patientId);
        return ResponseEntity.ok(SlotResponseDTO.from(
                slotService.markSlotAsBooked(slotId, patientId)));
    }

    // ===========================
    // BLOCK SLOT (DOCTOR)
    // ===========================
    @PreAuthorize("hasRole('DOCTOR')")
    @PutMapping("/{slotId}/block")
    @Operation(summary = "Block a slot")
    public ResponseEntity<SlotResponseDTO> blockSlot(@PathVariable Long slotId) {
        Long doctorId = SecurityUtils.currentUserIdLong();
        log.info("AUDIT slot-block | slotId={} doctorId={}", slotId, doctorId);
        return ResponseEntity.ok(SlotResponseDTO.from(
                slotService.blockSlot(slotId, doctorId)));
    }

    // ===========================
    // CANCEL SLOT (PATIENT)
    // patientId is derived from JWT — never accepted from the client.
    // ===========================
    @PreAuthorize("hasRole('PATIENT') or hasRole('ADMIN')")
    @PutMapping("/{slotId}/cancel")
    @Operation(summary = "Cancel a held or booked slot")
    public ResponseEntity<SlotResponseDTO> cancelSlot(@PathVariable Long slotId) {
        Long patientId = SecurityUtils.currentUserIdLong();
        log.info("AUDIT slot-cancel | slotId={} patientId={}", slotId, patientId);
        return ResponseEntity.ok(SlotResponseDTO.from(
                slotService.cancelSlot(slotId, patientId)));
    }

    // ===========================
    // VERIFY SLOT AVAILABILITY (authenticated)
    // ===========================
    @PreAuthorize("isAuthenticated()")
    @GetMapping("/{slotId}/availability")
    @Operation(summary = "Verify slot availability")
    public ResponseEntity<SlotAvailabilityResponseDTO> verifySlotAvailability(
            @PathVariable Long slotId) {
        boolean available = slotService.isSlotAvailable(slotId);
        return ResponseEntity.ok(new SlotAvailabilityResponseDTO(slotId, available));
    }

    // ======================================
    // FETCH ALL AVAILABLE SLOTS (PUBLIC)
    // ======================================
    @GetMapping("/available")
    @Operation(summary = "Get all available slots")
    public ResponseEntity<List<SlotResponseDTO>> getAllAvailableSlots() {
        List<SlotResponseDTO> response = slotService.getAllAvailableSlots()
                .stream().map(SlotResponseDTO::from).toList();
        return ResponseEntity.ok(response);
    }

    // ==================================================
    // FETCH AVAILABLE SLOTS BY DOCTOR ID (PUBLIC)
    // ==================================================
    @GetMapping("/available/doctor/{doctorId}")
    @Operation(summary = "Get available slots by doctor")
    public ResponseEntity<List<SlotResponseDTO>> getAvailableSlotsByDoctor(
            @PathVariable Long doctorId) {
        List<SlotResponseDTO> response = slotService.getAllAvailableSlotsByDoctor(doctorId)
                .stream().map(SlotResponseDTO::from).toList();
        return ResponseEntity.ok(response);
    }
}
