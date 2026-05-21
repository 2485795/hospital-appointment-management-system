package com.cts.hams.auth.config;

import com.cts.hams.auth.model.User;
import com.cts.hams.auth.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Slf4j
@Component
public class AdminBootstrap implements CommandLineRunner {

    private final UserRepository userRepo;
    private final PasswordEncoder passwordEncoder;

    @Value("${admin.bootstrap.email:admin@hams.com}")
    private String adminEmail;

    @Value("${admin.bootstrap.password:Admin@123!}")
    private String adminPassword;

    public AdminBootstrap(UserRepository userRepo, PasswordEncoder passwordEncoder) {
        this.userRepo        = userRepo;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        String email = adminEmail.trim().toLowerCase();
        String newHash = passwordEncoder.encode(adminPassword);

        Optional<User> existing = userRepo.findByEmail(email);

        if (existing.isPresent()) {
            // Account exists — always sync password, role, and active status
            // so a stale / wrong-password account never blocks login.
            User admin = existing.get();
            admin.setPasswordHash(newHash);
            admin.setRole("ADMIN");
            admin.setIsActive(true);
            admin.setDeletedAt(null);
            userRepo.save(admin);
            log.info("AdminBootstrap: admin account refreshed ({})", email);
        } else {
            // First boot — create the account from scratch.
            User admin = new User();
            admin.setEmail(email);
            admin.setPasswordHash(newHash);
            admin.setRole("ADMIN");
            admin.setIsActive(true);
            userRepo.save(admin);
            log.info("AdminBootstrap: admin account created ({})", email);
        }
    }
}
