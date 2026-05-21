package com.cts.hams.auth.controller;

import com.cts.hams.auth.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/auth/_diag")
@PreAuthorize("hasRole('ADMIN')")
@RequiredArgsConstructor
public class DiagnosticsController {

    private final UserRepository users;

    @GetMapping("/summary")
    public ResponseEntity<Map<String, Object>> summary() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("totalUsers", users.count());
        long admins   = users.findAll().stream().filter(u -> "ADMIN".equals(u.getRole())).count();
        long doctors  = users.findAll().stream().filter(u -> "DOCTOR".equals(u.getRole())).count();
        long patients = users.findAll().stream().filter(u -> "PATIENT".equals(u.getRole())).count();
        out.put("admins",   admins);
        out.put("doctors",  doctors);
        out.put("patients", patients);
        return ResponseEntity.ok(out);
    }

    /** Lightweight per-role user listing for the diagnostics UI. */
    @GetMapping("/users")
    public ResponseEntity<List<Map<String, Object>>> listUsers(
            @RequestParam(required = false) String role) {
        return ResponseEntity.ok(users.findAll().stream()
                .filter(u -> role == null || role.equalsIgnoreCase(u.getRole()))
                .map(u -> {
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("userId", u.getUserId());
                    m.put("email", u.getEmail());
                    m.put("role", u.getRole());
                    m.put("isActive", u.getIsActive());
                    return m;
                })
                .toList());
    }

    /** Hard-delete a user. Admin can wipe orphan accounts from the diagnostics page. */
    @DeleteMapping("/users/{userId}")
    public ResponseEntity<Map<String, Object>> deleteUser(@PathVariable Integer userId) {
        var u = users.findById(userId).orElse(null);
        if (u == null) {
            return ResponseEntity.ok(Map.of("deleted", false, "reason", "not found"));
        }
        if ("ADMIN".equals(u.getRole())) {
            return ResponseEntity.badRequest()
                    .body(Map.of("deleted", false, "reason", "refusing to delete an ADMIN account"));
        }
        users.delete(u);
        return ResponseEntity.ok(Map.of("deleted", true, "userId", userId, "email", u.getEmail()));
    }
}
