package com.cts.hams.pm.patientprofile.controller;

import com.cts.hams.pm.patientprofile.dto.PatientProfileRequestDTO;
import com.cts.hams.pm.patientprofile.dto.PatientProfileResponseDTO;
import com.cts.hams.pm.patientprofile.service.PatientProfileService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/patient-profiles")
@Tag(name = "Patient Profile", description = "APIs for patient profile management")
@SecurityRequirement(name = "Bearer Authentication")
public class PatientProfileController {

    @Autowired
    private PatientProfileService patientProfileService;

    @Operation(summary = "Create patient profile")
    @PreAuthorize("hasAnyRole('PATIENT', 'ADMIN')")
    @PostMapping
    public ResponseEntity<PatientProfileResponseDTO> createProfile(
            @Valid @RequestBody PatientProfileRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(patientProfileService.createProfile(dto));
    }

    @Operation(summary = "Get all patient profiles — Admin only")
    @PreAuthorize("hasRole('ADMIN')")
    @GetMapping
    public ResponseEntity<Page<PatientProfileResponseDTO>> getAllProfiles(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(patientProfileService.getAllProfiles(pageable));
    }

    @Operation(summary = "Get patient profile by userId")
    @PreAuthorize("hasAnyRole('PATIENT', 'ADMIN')")
    @GetMapping("/user/{userId}")
    public ResponseEntity<PatientProfileResponseDTO> getProfileByUserId(
            @PathVariable Integer userId) {
        return ResponseEntity.ok(patientProfileService.getProfileByUserId(userId));
    }

    @Operation(summary = "Get patient profile by patientId")
    @PreAuthorize("hasAnyRole('PATIENT', 'DOCTOR', 'ADMIN')")
    @GetMapping("/{patientId}")
    public ResponseEntity<PatientProfileResponseDTO> getProfileByPatientId(
            @PathVariable Integer patientId) {
        return ResponseEntity.ok(patientProfileService.getProfileByPatientId(patientId));
    }

    @Operation(summary = "Update patient profile")
    @PreAuthorize("hasAnyRole('PATIENT', 'ADMIN')")
    @PutMapping("/user/{userId}")
    public ResponseEntity<PatientProfileResponseDTO> updateProfile(
            @PathVariable Integer userId,
            @Valid @RequestBody PatientProfileRequestDTO dto) {
        return ResponseEntity.ok(patientProfileService.updateProfile(userId, dto));
    }

    @Operation(summary = "Deactivate patient account")
    @PreAuthorize("hasAnyRole('PATIENT', 'ADMIN')")
    @PutMapping("/user/{userId}/deactivate")
    public ResponseEntity<String> deactivateProfile(@PathVariable Integer userId) {
        return ResponseEntity.ok(patientProfileService.deactivateProfile(userId));
    }
}
