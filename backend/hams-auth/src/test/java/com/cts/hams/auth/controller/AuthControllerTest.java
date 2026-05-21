package com.cts.hams.auth.controller;

import com.cts.hams.auth.dto.AuthResponse;
import com.cts.hams.auth.dto.LoginRequest;
import com.cts.hams.auth.dto.RegisterRequest;
import com.cts.hams.auth.service.AuthService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.ResponseEntity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock  private AuthService authService;
    @InjectMocks private AuthController authController;

    @Test
    void register_returnsCreatedResponse() {
        RegisterRequest req = new RegisterRequest();
        req.setEmail("u@hams.com");
        req.setPassword("Password123!");
        req.setRole("PATIENT");

        AuthResponse mock = AuthResponse.builder()
                .accessToken("access").userId(1).role("PATIENT")
                .email("u@hams.com").message("Registration successful").build();
        when(authService.register(any(RegisterRequest.class))).thenReturn(mock);

        ResponseEntity<AuthResponse> response = authController.register(req);

        assertThat(response.getStatusCode().is2xxSuccessful()).isTrue();
        assertThat(response.getBody().getAccessToken()).isEqualTo("access");
    }

    @Test
    void login_returnsOk() {
        LoginRequest req = new LoginRequest();
        req.setEmail("u@hams.com");
        req.setPassword("Password123!");

        AuthResponse mock = AuthResponse.builder().accessToken("access")
                .message("Login successful").build();
        when(authService.login(any(LoginRequest.class))).thenReturn(mock);

        ResponseEntity<AuthResponse> response = authController.login(req);

        assertThat(response.getBody().getMessage()).isEqualTo("Login successful");
    }

    @Test
    void me_returnsIdentity() {
        ResponseEntity<AuthResponse> response =
                authController.me(5, "DOCTOR", "doc@hams.com");
        assertThat(response.getBody().getUserId()).isEqualTo(5);
    }
}
