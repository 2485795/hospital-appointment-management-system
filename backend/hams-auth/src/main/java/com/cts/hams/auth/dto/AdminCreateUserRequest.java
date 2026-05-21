package com.cts.hams.auth.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * Used by ADMIN-only endpoint to provision DOCTOR or ADMIN accounts.
 * The role list is wider than self-registration's {@link RegisterRequest}.
 */
@Data
public class AdminCreateUserRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Must be a valid email address")
    @Size(max = 100)
    private String email;

    @NotBlank(message = "Password is required")
    @Size(min = 8, max = 72)
    @Pattern(
        regexp = "^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[^A-Za-z0-9]).{8,}$",
        message = "Password must include upper, lower, digit, and special character"
    )
    private String password;

    @NotBlank(message = "Role is required")
    @Pattern(regexp = "PATIENT|DOCTOR|ADMIN",
             message = "Role must be PATIENT, DOCTOR or ADMIN")
    private String role;

    @Pattern(regexp = "^$|^\\+?[0-9 ()-]{6,20}$",
             message = "Phone number contains invalid characters")
    private String phoneNumber;
}
