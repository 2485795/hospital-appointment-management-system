package com.cts.hams.pm.controller;

import com.cts.hams.pm.doctorprofile.repository.DoctorProfileRepository;
import com.cts.hams.pm.doctorprofile.repository.SpecialisationRepository;
import com.cts.hams.pm.patientprofile.repository.PatientProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/profiles/_diag")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class DiagnosticsController {

    private final DoctorProfileRepository  docs;
    private final PatientProfileRepository pats;
    private final SpecialisationRepository specs;

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> summary() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("doctors",         docs.count());
        out.put("patients",        pats.count());
        out.put("specialisations", specs.count());
        return ResponseEntity.ok(out);
    }

    /** All user_ids that already have a doctor profile (used to detect orphan users). */
    @GetMapping("/doctor-user-ids")
    public ResponseEntity<java.util.List<Integer>> doctorUserIds() {
        return ResponseEntity.ok(docs.findAll().stream()
                .map(d -> d.getUserId())
                .filter(java.util.Objects::nonNull)
                .toList());
    }

    /** All user_ids that already have a patient profile. */
    @GetMapping("/patient-user-ids")
    public ResponseEntity<java.util.List<Integer>> patientUserIds() {
        return ResponseEntity.ok(pats.findAll().stream()
                .map(p -> p.getUserId())
                .filter(java.util.Objects::nonNull)
                .toList());
    }
}
