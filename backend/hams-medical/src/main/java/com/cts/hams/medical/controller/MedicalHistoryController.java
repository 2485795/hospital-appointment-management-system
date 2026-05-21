package com.cts.hams.medical.controller;

import com.cts.hams.medical.dto.ApiResponse;
import com.cts.hams.medical.dto.MedicalHistoryRequest;
import com.cts.hams.medical.dto.MedicalHistoryResponse;
import com.cts.hams.medical.service.MedicalHistoryService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/medical-history")
@RequiredArgsConstructor
public class MedicalHistoryController {

    private final MedicalHistoryService historyService;

    // DOCTOR only — create a new record
    @PostMapping
    @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<ApiResponse<MedicalHistoryResponse>> createHistory(
            @Valid @RequestBody MedicalHistoryRequest request) {
        MedicalHistoryResponse response = historyService.createHistory(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Medical history created successfully", response));
    }

    // DOCTOR, ADMIN, PATIENT — get single record by ID
    @GetMapping("/{historyId}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN', 'PATIENT')")
    public ResponseEntity<ApiResponse<MedicalHistoryResponse>> getHistoryById(
            @PathVariable Integer historyId) {
        return ResponseEntity.ok(
                ApiResponse.success("History fetched", historyService.getHistoryById(historyId)));
    }

    // DOCTOR, ADMIN, PATIENT — get all records for a patient (PATIENT can only fetch their own)
    @GetMapping("/patient/{patientId}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN', 'PATIENT')")
    public ResponseEntity<ApiResponse<List<MedicalHistoryResponse>>> getByPatient(
            @PathVariable Integer patientId) {
        return ResponseEntity.ok(
                ApiResponse.success("Patient history fetched",
                        historyService.getHistoryByPatientId(patientId)));
    }

    // DOCTOR, ADMIN — get all records handled by a doctor
    @GetMapping("/doctor/{doctorId}")
    @PreAuthorize("hasAnyRole('DOCTOR', 'ADMIN')")
    public ResponseEntity<ApiResponse<List<MedicalHistoryResponse>>> getByDoctor(
            @PathVariable Integer doctorId) {
        return ResponseEntity.ok(
                ApiResponse.success("Doctor history fetched",
                        historyService.getHistoryByDoctorId(doctorId)));
    }

    // DOCTOR only — update a record
    @PutMapping("/{historyId}")
    @PreAuthorize("hasRole('DOCTOR')")
    public ResponseEntity<ApiResponse<MedicalHistoryResponse>> updateHistory(
            @PathVariable Integer historyId,
            @Valid @RequestBody MedicalHistoryRequest request) {
        return ResponseEntity.ok(
                ApiResponse.success("Medical history updated",
                        historyService.updateHistory(historyId, request)));
    }

    // ADMIN only — delete a record
    @DeleteMapping("/{historyId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<ApiResponse<Void>> deleteHistory(@PathVariable Integer historyId) {
        historyService.deleteHistory(historyId);
        return ResponseEntity.ok(ApiResponse.success("Medical history deleted", null));
    }
}