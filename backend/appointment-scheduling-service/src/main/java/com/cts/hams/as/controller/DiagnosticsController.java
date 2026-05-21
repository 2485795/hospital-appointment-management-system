package com.cts.hams.as.controller;

import com.cts.hams.as.entity.Appointment;
import com.cts.hams.as.repository.AppointmentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/appointments/_diag")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class DiagnosticsController {

    private final AppointmentRepository repo;

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> summary() {
        var all = repo.findAll();
        Map<String, Long> byStatus = all.stream().collect(
                Collectors.groupingBy(a -> String.valueOf(a.getStatus()), Collectors.counting()));
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("total", all.size());
        out.put("byStatus", byStatus);
        return ResponseEntity.ok(out);
    }
}
