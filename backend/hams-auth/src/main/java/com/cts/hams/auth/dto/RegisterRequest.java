package com.cts.hams.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

@Data
public class RegisterRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Must be a valid email address")
    @Size(max = 100, message = "Email must be at most 100 characters")
    private String email;

    /**
     * Password rules: 8+ chars, at least one upper, one lower, one digit,
     * one special char. Reject control characters and whitespace-only.
     */
    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 72, message = "Password must be 8-72 characters")
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$",
        message = "Password must include upper, lower, digit, and special character"
    )
    private String password;

    /**
     * Self-registration is restricted to PATIENT only.
     * DOCTOR and ADMIN accounts must be provisioned by an existing admin
     * via POST /auth/admin/users.
     */
    @NotBlank(message = "Role is required")
    @Pattern(regexp = "PATIENT",
             message = "Self-registration is allowed only for PATIENT accounts")
    private String role;

    @Pattern(regexp = "^$|^\\+?[0-9 ()-]{6,20}$",
             message = "Phone number contains invalid characters")
    private String phoneNumber;
}
