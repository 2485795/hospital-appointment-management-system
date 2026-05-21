package com.cts.hams.auth.controller;

import com.cts.hams.auth.dto.AdminCreateUserRequest;
import com.cts.hams.auth.dto.AuthResponse;
import com.cts.hams.auth.dto.LoginRequest;
import com.cts.hams.auth.dto.RefreshRequest;
import com.cts.hams.auth.dto.RegisterRequest;
import com.cts.hams.auth.dto.ResetPasswordRequest;
import com.cts.hams.auth.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(
            @Valid @RequestBody RegisterRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(req));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(
            @Valid @RequestBody LoginRequest req) {
        return ResponseEntity.ok(authService.login(req));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @Valid @RequestBody RefreshRequest req) {
        return ResponseEntity.ok(authService.refresh(req.getRefreshToken()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            authService.logout(header.substring(7).trim());
        }
        return ResponseEntity.noContent().build();
    }

    /** Public: reset password by email (no OTP — email acts as identity proof). */
    @PostMapping("/reset-password")
    public ResponseEntity<Void> resetPassword(
            @Valid @RequestBody ResetPasswordRequest req) {
        authService.resetPassword(req);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/me")
    public ResponseEntity<AuthResponse> me(
            @RequestAttribute("userId") Integer userId,
            @RequestAttribute("role")   String role,
            @RequestAttribute("email")  String email) {
        return ResponseEntity.ok(AuthResponse.builder()
                .userId(userId).role(role).email(email).message("Token is valid")
                .build());
    }

    @GetMapping("/admin/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<String> adminOnly() {
        return ResponseEntity.ok("Admin access granted");
    }

    /** Admin-only: provision a DOCTOR or ADMIN account. */
    @PostMapping("/admin/users")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AuthResponse> adminCreateUser(
            @Valid @RequestBody AdminCreateUserRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(authService.adminCreateUser(req));
    }

    /** Admin-only: deactivate a user account so they can no longer log in. */
    @PutMapping("/admin/users/{userId}/deactivate")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deactivateUser(@PathVariable Integer userId) {
        authService.deactivateUser(userId);
        return ResponseEntity.noContent().build();
    }

    /** Admin-only: batch-fetch emails for a list of userIds. Returns { userId: email } map. */
    @PostMapping("/admin/users/emails")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Map<Integer, String>> getUserEmails(@RequestBody List<Integer> userIds) {
        return ResponseEntity.ok(authService.getEmailsByUserIds(userIds));
    }
}
