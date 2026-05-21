package com.cts.hams.dss.controller;

import com.cts.hams.dss.model.Slot;
import com.cts.hams.dss.model.SlotStatus;
import com.cts.hams.dss.repository.SlotRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Admin-only diagnostics. Lets the admin diagnostics page see exactly what
 * the slot DB contains without anyone touching MySQL directly.
 */
@RestController
@RequestMapping("/api/slots/_diag")
@RequiredArgsConstructor
public class DiagnosticsController {

    private final SlotRepository repo;

    /** High-level counters per status, plus orphan / corrupt detection. */
    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> summary() {
        List<Slot> all = repo.findAll();
        Map<String, Long> byStatus = all.stream()
                .collect(Collectors.groupingBy(
                        s -> String.valueOf(s.getStatus()),
                        Collectors.counting()));

        long corruptDate = all.stream().filter(s -> s.getSlotDate() == null).count();
        long corruptTime = all.stream().filter(s -> s.getStartTime() == null).count();

        Map<Long, Long> perDoctor = all.stream()
                .filter(s -> s.getStatus() == SlotStatus.AVAILABLE)
                .collect(Collectors.groupingBy(Slot::getDoctorId, Collectors.counting()));

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("total", all.size());
        out.put("byStatus", byStatus);
        out.put("corruptNullDate", corruptDate);
        out.put("corruptNullTime", corruptTime);
        out.put("availablePerDoctor", perDoctor);
        return ResponseEntity.ok(out);
    }

    /** Last-N rows so admin can eyeball the actual data. */
    @GetMapping("/recent")
    public ResponseEntity<List<Map<String, Object>>> recent(
            @RequestParam(defaultValue = "20") int limit) {
        return ResponseEntity.ok(repo.findAll().stream()
                .sorted(Comparator.comparing(Slot::getSlotId).reversed())
                .limit(limit)
                .map(s -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("slotId", s.getSlotId());
                    m.put("doctorId", s.getDoctorId());
                    m.put("slotDate", s.getSlotDate());
                    m.put("startTime", s.getStartTime());
                    m.put("status", s.getStatus());
                    m.put("heldByPatientId", s.getHeldByPatientId());
                    return m;
                })
                .toList());
    }

    /** One-click cleanup of corrupt rows. */
    @DeleteMapping("/corrupt")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> deleteCorrupt() {
        List<Slot> bad = repo.findAll().stream()
                .filter(s -> s.getSlotDate() == null || s.getStartTime() == null)
                .toList();
        repo.deleteAll(bad);
        return ResponseEntity.ok(Map.of("deleted", bad.size()));
    }

    /**
     * Realign slots whose doctor_id is in the supplied "from->to" map.
     * Body: { "1": 2, "4": 2 }   maps slots with doctor_id=1 → 2, and 4 → 2.
     * Returns how many rows were updated per source id.
     */
    @PostMapping("/realign")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<String, Object>> realign(@RequestBody Map<String, Long> mapping) {
        Map<String, Object> out = new LinkedHashMap<>();
        int total = 0;
        for (var e : mapping.entrySet()) {
            long fromId = Long.parseLong(e.getKey());
            long toId   = e.getValue();
            int n = 0;
            for (Slot s : repo.findAll()) {
                if (s.getDoctorId() != null && s.getDoctorId() == fromId) {
                    s.setDoctorId(toId);
                    repo.save(s);
                    n++;
                }
            }
            out.put(fromId + "→" + toId, n);
            total += n;
        }
        out.put("total", total);
        return ResponseEntity.ok(out);
    }

    /** Distinct doctor_ids currently present in the slot table. */
    @GetMapping("/distinct-doctor-ids")
    public ResponseEntity<List<Long>> distinctDoctorIds() {
        return ResponseEntity.ok(repo.findAll().stream()
                .map(Slot::getDoctorId)
                .filter(Objects::nonNull)
                .distinct()
                .sorted()
                .toList());
    }
}
