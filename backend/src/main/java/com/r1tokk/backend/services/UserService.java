package com.r1tokk.backend.services;

import com.r1tokk.backend.dto.CreateUserRequestDto;
import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.entities.UserGroup;
import com.r1tokk.backend.exceptions.AuthException;
import com.r1tokk.backend.repositories.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;

    @Transactional
    public UserEntity createUser(CreateUserRequestDto request) {
        if (request == null
                || request.getUsername() == null || request.getUsername().isBlank()
                || request.getEmail() == null || request.getEmail().isBlank()
                || request.getPassword() == null || request.getPassword().length() < 6) {
            throw new AuthException(
                    HttpStatus.BAD_REQUEST,
                    "Ім'я користувача, email та пароль (мінімум 6 символів) є обов'язковими"
            );
        }

        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();

        if (userRepo.findByEmailIgnoreCase(email).isPresent()) {
            throw new AuthException(HttpStatus.CONFLICT, "Користувач із таким email вже зареєстрований");
        }
        if (userRepo.findByUsernameIgnoreCase(username).isPresent()) {
            throw new AuthException(HttpStatus.CONFLICT, "Це ім'я користувача вже зайняте");
        }

        UserGroup group = request.getUserGroup() != null ? request.getUserGroup() : UserGroup.USER;

        UserEntity user = UserEntity.builder()
                .username(username)
                .email(email)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .userGroup(group)
                .failedLoginAttempts(0)
                .build();

        return userRepo.save(user);
    }

    @Transactional(readOnly = true)
    public UserEntity getUserById(UUID userId) {
        return userRepo.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));
    }

    @Transactional(readOnly = true)
    public UserEntity getUserByEmail(String email) {
        return userRepo.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("User with this email not found"));
    }

    @Transactional(readOnly = true)
    public UserEntity getUserByUsername(String username) {
        return userRepo.findByUsernameIgnoreCase(username)
                .orElseThrow(() -> new RuntimeException("User with this username not found"));
    }

    @Transactional(readOnly = true)
    public List<UserEntity> searchUsersByEmail(String emailQuery) {
        if (emailQuery == null || emailQuery.isBlank()) {
            return List.of();
        }
        String trimmed = emailQuery.trim();
        Map<UUID, UserEntity> deduplicated = new LinkedHashMap<>();
        userRepo.findByEmailIgnoreCase(trimmed)
                .ifPresent(u -> deduplicated.put(u.getUserId(), u));
        for (UserEntity u : userRepo.findTop50ByEmailContainingIgnoreCaseOrderByUsernameAsc(trimmed)) {
            deduplicated.putIfAbsent(u.getUserId(), u);
        }
        return new ArrayList<>(deduplicated.values());
    }

    @Transactional(readOnly = true)
    public List<UserEntity> searchUsersByUsername(String usernameQuery) {
        if (usernameQuery == null || usernameQuery.isBlank()) {
            return List.of();
        }
        String trimmed = usernameQuery.trim();
        Map<UUID, UserEntity> deduplicated = new LinkedHashMap<>();
        userRepo.findByUsernameIgnoreCase(trimmed)
                .ifPresent(u -> deduplicated.put(u.getUserId(), u));
        for (UserEntity u : userRepo.findTop50ByUsernameContainingIgnoreCaseOrderByUsernameAsc(trimmed)) {
            deduplicated.putIfAbsent(u.getUserId(), u);
        }
        return new ArrayList<>(deduplicated.values());
    }
}
