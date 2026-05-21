package com.cts.hams.auth.service;

import com.cts.hams.auth.dto.AuthResponse;
import com.cts.hams.auth.dto.LoginRequest;
import com.cts.hams.auth.dto.RegisterRequest;
import com.cts.hams.auth.exception.AccountLockedException;
import com.cts.hams.auth.exception.AuthException;
import com.cts.hams.auth.model.User;
import com.cts.hams.auth.repository.UserRepository;
import com.cts.hams.auth.security.JwtUtil;
import com.cts.hams.auth.security.TokenBlacklist;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock private UserRepository userRepo;
    @Mock private PasswordEncoder passwordEncoder;
    @Mock private JwtUtil jwtUtil;
    @Mock private LoginThrottlingService throttle;
    @Mock private TokenBlacklist blacklist;

    @InjectMocks private AuthService authService;

    private RegisterRequest registerRequest;
    private LoginRequest loginRequest;
    private User savedUser;

    @BeforeEach
    void setUp() {
        registerRequest = new RegisterRequest();
        registerRequest.setEmail("test@hams.com");
        registerRequest.setPassword("Password123!");
        registerRequest.setRole("PATIENT");

        loginRequest = new LoginRequest();
        loginRequest.setEmail("test@hams.com");
        loginRequest.setPassword("Password123!");

        savedUser = new User();
        savedUser.setUserId(1);
        savedUser.setEmail("test@hams.com");
        savedUser.setRole("PATIENT");
        savedUser.setPasswordHash("hashedPassword");
        savedUser.setIsActive(true);
    }

    @Test
    void register_success_returnsTokens() {
        when(userRepo.existsByEmail("test@hams.com")).thenReturn(false);
        when(passwordEncoder.encode(anyString())).thenReturn("hashedPassword");
        when(userRepo.save(any(User.class))).thenReturn(savedUser);
        when(jwtUtil.generateAccessToken(anyInt(), anyString(), anyString())).thenReturn("access");
        when(jwtUtil.generateRefreshToken(anyInt(), anyString(), anyString())).thenReturn("refresh");

        AuthResponse response = authService.register(registerRequest);

        assertThat(response.getAccessToken()).isEqualTo("access");
        assertThat(response.getRefreshToken()).isEqualTo("refresh");
        assertThat(response.getEmail()).isEqualTo("test@hams.com");
    }

    @Test
    void register_duplicate_throwsGeneric() {
        when(userRepo.existsByEmail("test@hams.com")).thenReturn(true);

        assertThatThrownBy(() -> authService.register(registerRequest))
                .isInstanceOf(AuthException.class);
    }

    @Test
    void login_success_returnsTokens() {
        when(throttle.isLocked(anyString())).thenReturn(false);
        when(userRepo.findByEmail("test@hams.com")).thenReturn(Optional.of(savedUser));
        when(passwordEncoder.matches("Password123!", "hashedPassword")).thenReturn(true);
        when(jwtUtil.generateAccessToken(anyInt(), anyString(), anyString())).thenReturn("access");
        when(jwtUtil.generateRefreshToken(anyInt(), anyString(), anyString())).thenReturn("refresh");

        AuthResponse response = authService.login(loginRequest);

        assertThat(response.getAccessToken()).isEqualTo("access");
    }

    @Test
    void login_invalidCredentials_throwsGeneric() {
        when(throttle.isLocked(anyString())).thenReturn(false);
        when(userRepo.findByEmail("test@hams.com")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> authService.login(loginRequest))
                .isInstanceOf(AuthException.class)
                .hasMessageContaining("Invalid");
    }

    @Test
    void login_locked_throwsLocked() {
        when(throttle.isLocked(anyString())).thenReturn(true);

        assertThatThrownBy(() -> authService.login(loginRequest))
                .isInstanceOf(AccountLockedException.class);
    }
}
