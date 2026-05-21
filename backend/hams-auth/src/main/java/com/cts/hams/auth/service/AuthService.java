package com.cts.hams.auth.service;

import com.cts.hams.auth.dto.AdminCreateUserRequest;
import com.cts.hams.auth.dto.AuthResponse;
import com.cts.hams.auth.dto.LoginRequest;
import com.cts.hams.auth.dto.RegisterRequest;
import com.cts.hams.auth.dto.ResetPasswordRequest;
import com.cts.hams.auth.exception.AccountLockedException;
import com.cts.hams.auth.exception.AuthException;
import com.cts.hams.auth.model.User;
import com.cts.hams.auth.repository.UserRepository;
import com.cts.hams.auth.security.JwtUtil;
import com.cts.hams.auth.security.TokenBlacklist;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AuthService {

    private static final String GENERIC_LOGIN_FAILURE = "Invalid email or password";

    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtUtil jwtUtil;
    private final LoginThrottlingService throttle;
    private final TokenBlacklist blacklist;

    @Value("${jwt.expiration.ms:900000}")
    private long accessTokenTtlMs;

    public AuthService(UserRepository userRepo,
                       PasswordEncoder passwordEncoder,
                       JwtUtil jwtUtil,
                       LoginThrottlingService throttle,
                       TokenBlacklist blacklist) {
        this.userRepo        = userRepo;
        this.passwordEncoder = passwordEncoder;
        this.jwtUtil         = jwtUtil;
        this.throttle        = throttle;
        this.blacklist       = blacklist;
    }

    @Transactional
    public AuthResponse register(RegisterRequest req) {
        String email = normalize(req.getEmail());

        if (userRepo.existsByEmail(email)) {
            // Audit, but don't tell the caller whether the email exists —
            // surfaces account-enumeration. Return a generic conflict.
            log.warn("AUDIT register-conflict | email={}", email);
            throw new AuthException("Registration could not be completed");
        }

        User user = new User();
        user.setEmail(email);
        user.setRole(req.getRole());
        user.setPhoneNumber(req.getPhoneNumber());
        user.setIsActive(true);
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));

        User saved = userRepo.save(user);

        log.info("AUDIT register-success | userId={} role={}",
                saved.getUserId(), saved.getRole());

        return buildAuthResponse(saved, "Registration successful");
    }

    /**
     * Admin-only: provision a DOCTOR or ADMIN account. Does NOT auto-login —
     * we just return the new userId/email so the admin UI can navigate on.
     */
    @Transactional
    public AuthResponse adminCreateUser(AdminCreateUserRequest req) {
        String email = normalize(req.getEmail());
        if (userRepo.existsByEmail(email)) {
            throw new AuthException("An account with this email already exists");
        }
        User user = new User();
        user.setEmail(email);
        user.setRole(req.getRole());
        user.setPhoneNumber(req.getPhoneNumber());
        user.setIsActive(true);
        user.setPasswordHash(passwordEncoder.encode(req.getPassword()));
        User saved = userRepo.save(user);

        log.info("AUDIT admin-create-user | userId={} role={}",
                saved.getUserId(), saved.getRole());

        return AuthResponse.builder()
                .userId(saved.getUserId())
                .role(saved.getRole())
                .email(saved.getEmail())
                .message(saved.getRole() + " account created")
                .build();
    }

    @Transactional
    public AuthResponse login(LoginRequest req) {
        String email = normalize(req.getEmail());

        if (throttle.isLocked(email)) {
            log.warn("AUDIT login-locked | email={}", email);
            throw new AccountLockedException(
                    "Account temporarily locked due to repeated failed logins");
        }

        User user = userRepo.findByEmail(email).orElse(null);

        // Always run a hash comparison even when the user is missing to
        // make timing-based account enumeration harder.
        boolean ok;
        if (user == null) {
            passwordEncoder.matches(req.getPassword(),
                    "$2a$12$abcdefghijklmnopqrstuv0000000000000000000000000000000000");
            ok = false;
        } else {
            ok = passwordEncoder.matches(req.getPassword(), user.getPasswordHash());
        }

        if (user == null || !ok || user.getDeletedAt() != null
                || Boolean.FALSE.equals(user.getIsActive())) {
            throttle.recordFailure(email);
            log.warn("AUDIT login-failure | email={}", email);
            throw new AuthException(GENERIC_LOGIN_FAILURE);
        }

        throttle.recordSuccess(email);
        log.info("AUDIT login-success | userId={} role={}",
                user.getUserId(), user.getRole());

        return buildAuthResponse(user, "Login successful");
    }

    public AuthResponse refresh(String refreshToken) {
        Claims claims;
        try {
            claims = jwtUtil.parse(refreshToken);
        } catch (JwtException ex) {
            throw new AuthException("Invalid or expired refresh token");
        }
        String type = (String) claims.get("type");
        if (!"refresh".equals(type)) {
            throw new AuthException("Token is not a refresh token");
        }
        if (blacklist.isRevoked(claims.getId())) {
            throw new AuthException("Refresh token has been revoked");
        }
        Integer userId = Integer.parseInt(claims.getSubject());
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new AuthException("User no longer exists"));
        if (Boolean.FALSE.equals(user.getIsActive()) || user.getDeletedAt() != null) {
            throw new AuthException("Account is not active");
        }
        // Rotate refresh token: revoke the one just used.
        blacklist.revoke(claims.getId(), claims.getExpiration().getTime());
        log.info("AUDIT token-refresh | userId={}", userId);
        return buildAuthResponse(user, "Token refreshed");
    }


    @Transactional
    public void deactivateUser(Integer userId) {
        User user = userRepo.findById(userId)
                .orElseThrow(() -> new AuthException("User not found"));
        user.setIsActive(false);
        userRepo.save(user);
        log.info("AUDIT deactivate-user | userId={}", userId);
    }

    /** Returns a map of userId → email for the given userIds. Missing users are silently skipped. */
    @Transactional(readOnly = true)
    public Map<Integer, String> getEmailsByUserIds(List<Integer> userIds) {
        return userRepo.findAllById(userIds).stream()
                .collect(Collectors.toMap(User::getUserId, User::getEmail));
    }

    @Transactional
    public void resetPassword(ResetPasswordRequest req) {
        String email = normalize(req.getEmail());
        User user = userRepo.findByEmail(email)
                .orElseThrow(() -> new AuthException("No account found with that email address"));
        if (Boolean.FALSE.equals(user.getIsActive()) || user.getDeletedAt() != null) {
            throw new AuthException("This account is inactive. Please contact your administrator.");
        }
        user.setPasswordHash(passwordEncoder.encode(req.getNewPassword()));
        userRepo.save(user);
        log.info("AUDIT reset-password | userId={}", user.getUserId());
    }

    public void logout(String accessToken) {
        try {
            Claims c = jwtUtil.parse(accessToken);
            blacklist.revoke(c.getId(), c.getExpiration().getTime());
            log.info("AUDIT logout | userId={}", c.getSubject());
        } catch (JwtException ignored) {
            // already invalid — nothing to revoke
        }
    }

    private AuthResponse buildAuthResponse(User user, String message) {
        String access  = jwtUtil.generateAccessToken(user.getUserId(),
                user.getEmail(), user.getRole());
        String refresh = jwtUtil.generateRefreshToken(user.getUserId(),
                user.getEmail(), user.getRole());
        return AuthResponse.builder()
                .accessToken(access)
                .refreshToken(refresh)
                .expiresInMs(accessTokenTtlMs)
                .userId(user.getUserId())
                .role(user.getRole())
                .email(user.getEmail())
                .message(message)
                .build();
    }

    private String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase();
    }
}
