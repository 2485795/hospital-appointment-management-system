package com.cts.hams.pm.doctorprofile.controller;

import com.cts.hams.pm.doctorprofile.dto.DoctorProfileRequestDTO;
import com.cts.hams.pm.doctorprofile.dto.DoctorProfileResponseDTO;
import com.cts.hams.pm.doctorprofile.service.DoctorProfileService;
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
@RequestMapping("/api/doctor-profiles")
@Tag(name = "Doctor Profile", description = "APIs for doctor profile management")
@SecurityRequirement(name = "Bearer Authentication")
public class DoctorProfileController {

    @Autowired
    private DoctorProfileService doctorProfileService;

    @Operation(summary = "Create doctor profile")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    @PostMapping
    public ResponseEntity<DoctorProfileResponseDTO> createProfile(
            @Valid @RequestBody DoctorProfileRequestDTO dto) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(doctorProfileService.createProfile(dto));
    }

    @Operation(summary = "Get all doctor profiles")
    @PreAuthorize("hasAnyRole('PATIENT','DOCTOR','ADMIN')")
    @GetMapping
    public ResponseEntity<Page<DoctorProfileResponseDTO>> getAllProfiles(
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(doctorProfileService.getAllProfiles(pageable));
    }

    @Operation(summary = "Get doctor profile by userId")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    @GetMapping("/user/{userId}")
    public ResponseEntity<DoctorProfileResponseDTO> getProfileByUserId(
            @PathVariable Integer userId) {
        return ResponseEntity.ok(doctorProfileService.getProfileByUserId(userId));
    }

    @Operation(summary = "Get doctor profile by doctorId")
    @PreAuthorize("hasAnyRole('PATIENT','DOCTOR','ADMIN')")
    @GetMapping("/{doctorId}")
    public ResponseEntity<DoctorProfileResponseDTO> getProfileByDoctorId(
            @PathVariable Integer doctorId) {
        return ResponseEntity.ok(doctorProfileService.getProfileByDoctorId(doctorId));
    }

    @Operation(summary = "Update doctor profile")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    @PutMapping("/user/{userId}")
    public ResponseEntity<DoctorProfileResponseDTO> updateProfile(
            @PathVariable Integer userId,
            @Valid @RequestBody DoctorProfileRequestDTO dto) {
        return ResponseEntity.ok(doctorProfileService.updateProfile(userId, dto));
    }

    @Operation(summary = "Deactivate doctor account")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    @PutMapping("/user/{userId}/deactivate")
    public ResponseEntity<String> deactivateProfile(@PathVariable Integer userId) {
        return ResponseEntity.ok(doctorProfileService.deactivateProfile(userId));
    }
}
