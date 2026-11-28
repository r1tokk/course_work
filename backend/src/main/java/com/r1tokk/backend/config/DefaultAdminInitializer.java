package com.r1tokk.backend.config;

import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.entities.UserGroup;
import com.r1tokk.backend.repositories.UserRepo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.security.SecureRandom;

@Slf4j
@Component
@RequiredArgsConstructor
public class DefaultAdminInitializer implements ApplicationRunner {

    private static final String PASSWORD_CHARS =
            "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789!@#$%^&*()-_=+";
    private static final int GENERATED_PASSWORD_LENGTH = 20;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;

    @Value("${ADMIN_USERNAME:admin}")
    private String adminUsername;

    @Value("${ADMIN_EMAIL:admin@example.com}")
    private String adminEmail;

    @Value("${ADMIN_PASSWORD:}")
    private String adminPassword;

    @Override
    public void run(ApplicationArguments args) {
        if (userRepo.findByEmail(adminEmail).isPresent()) {
            return;
        }

        boolean generated = false;
        String rawPassword = adminPassword;

        if (rawPassword == null || rawPassword.isBlank()) {
            rawPassword = generateRandomPassword(GENERATED_PASSWORD_LENGTH);
            generated = true;
        }

        UserEntity admin = UserEntity.builder()
                .username(adminUsername)
                .email(adminEmail)
                .passwordHash(passwordEncoder.encode(rawPassword))
                .userGroup(UserGroup.ADMIN)
                .failedLoginAttempts(0)
                .build();

        try {
            userRepo.save(admin);
            if (generated) {
                log.warn("ADMIN_PASSWORD env variable not set. Created default ADMIN user '{}' with generated password: {}",
                        adminEmail, rawPassword);
            } else {
                log.info("Created default ADMIN user '{}' using ADMIN_PASSWORD from environment.", adminEmail);
            }
        } catch (DataIntegrityViolationException ex) {
            log.info("Default ADMIN user '{}' was already created by another instance.", adminEmail);
        }
    }

    private String generateRandomPassword(int length) {
        StringBuilder sb = new StringBuilder(length);
        for (int i = 0; i < length; i++) {
            int idx = SECURE_RANDOM.nextInt(PASSWORD_CHARS.length());
            sb.append(PASSWORD_CHARS.charAt(idx));
        }
        return sb.toString();
    }
}