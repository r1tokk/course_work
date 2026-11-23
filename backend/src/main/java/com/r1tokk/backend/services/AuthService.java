package com.r1tokk.backend.services;

import com.r1tokk.backend.dto.AuthResponseDto;
import com.r1tokk.backend.dto.AuthUserDto;
import com.r1tokk.backend.dto.LoginRequestDto;
import com.r1tokk.backend.dto.RegisterRequestDto;
import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.entities.UserGroup;
import com.r1tokk.backend.exceptions.AuthException;
import com.r1tokk.backend.repositories.UserRepo;
import com.r1tokk.backend.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class AuthService {

    private final UserRepo userRepo;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Value("${auth.login.max-attempts:5}")
    private int maxAttempts;

    @Value("${auth.login.lock-duration-minutes:15}")
    private int lockDurationMinutes;

    private final Map<String, AttemptRecord> unknownAttemptTracker = new ConcurrentHashMap<>();

    @Transactional(noRollbackFor = AuthException.class)
    public AuthResponseDto login(LoginRequestDto request, String clientIp) {
        if (request.getIdentifier() == null || request.getIdentifier().isBlank()
                || request.getPassword() == null || request.getPassword().isBlank()) {
            throw new AuthException(HttpStatus.BAD_REQUEST, "Email/username and password are required");
        }

        String identifier = request.getIdentifier().trim();
        LocalDateTime now = LocalDateTime.now();

        Optional<UserEntity> userOpt = userRepo.findByEmail(identifier)
                .or(() -> userRepo.findByUsername(identifier));

        if (userOpt.isEmpty()) {
            handleUnknownIdentifierFailure(clientIp, now);
        }

        UserEntity user = userOpt.get();

        if (user.getLockedUntil() != null) {
            if (user.getLockedUntil().isAfter(now)) {
                long remainingMin = Math.max(1, Duration.between(now, user.getLockedUntil()).toMinutes() + 1);
                throw new AuthException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Account is temporarily locked due to too many failed attempts. Try again in ~" + remainingMin + " min.",
                        0,
                        user.getLockedUntil()
                );
            }
            // Lock expired -> reset counters
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
        }

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            int attempts = (user.getFailedLoginAttempts() == null ? 0 : user.getFailedLoginAttempts()) + 1;
            user.setFailedLoginAttempts(attempts);

            if (attempts >= maxAttempts) {
                LocalDateTime lockUntil = now.plusMinutes(lockDurationMinutes);
                user.setLockedUntil(lockUntil);
                userRepo.save(user);
                throw new AuthException(
                        HttpStatus.TOO_MANY_REQUESTS,
                        "Too many failed login attempts (" + maxAttempts + "). Account locked for " + lockDurationMinutes + " minutes.",
                        0,
                        lockUntil
                );
            }

            userRepo.save(user);
            int remaining = maxAttempts - attempts;
            throw new AuthException(
                    HttpStatus.UNAUTHORIZED,
                    "Invalid credentials. Remaining attempts: " + remaining,
                    remaining,
                    null
            );
        }

        // Successful login -> reset attempt counters
        if (user.getFailedLoginAttempts() > 0 || user.getLockedUntil() != null) {
            user.setFailedLoginAttempts(0);
            user.setLockedUntil(null);
            userRepo.save(user);
        }
        unknownAttemptTracker.remove(clientIp);

        String token = jwtService.generateToken(user);
        return AuthResponseDto.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresInMs(jwtService.getExpirationMs())
                .user(AuthUserDto.from(user))
                .build();
    }

    @Transactional
    public AuthResponseDto register(RegisterRequestDto request) {
        if (request.getUsername() == null || request.getUsername().isBlank()
                || request.getEmail() == null || request.getEmail().isBlank()
                || request.getPassword() == null || request.getPassword().length() < 6) {
            throw new AuthException(
                    HttpStatus.BAD_REQUEST,
                    "Username, email, and a password of at least 6 characters are required"
            );
        }

        String username = request.getUsername().trim();
        String email = request.getEmail().trim().toLowerCase();

        if (userRepo.findByEmail(email).isPresent()) {
            throw new AuthException(HttpStatus.CONFLICT, "Email is already registered");
        }
        if (userRepo.findByUsername(username).isPresent()) {
            throw new AuthException(HttpStatus.CONFLICT, "Username is already taken");
        }

        UserEntity user = UserEntity.builder()
                .username(username)
                .email(email)
                .passwordHash(passwordEncoder.encode(request.getPassword()))
                .userGroup(UserGroup.USER)
                .failedLoginAttempts(0)
                .build();

        UserEntity saved = userRepo.save(user);
        String token = jwtService.generateToken(saved);

        return AuthResponseDto.builder()
                .token(token)
                .tokenType("Bearer")
                .expiresInMs(jwtService.getExpirationMs())
                .user(AuthUserDto.from(saved))
                .build();
    }

    private void handleUnknownIdentifierFailure(String clientIp, LocalDateTime now) {
        AttemptRecord record = unknownAttemptTracker.compute(clientIp, (ip, existing) -> {
            if (existing == null || (existing.lockedUntil != null && !existing.lockedUntil.isAfter(now))) {
                return new AttemptRecord(1, null);
            }
            if (existing.lockedUntil != null && existing.lockedUntil.isAfter(now)) {
                return existing;
            }
            int next = existing.attempts + 1;
            LocalDateTime lock = next >= maxAttempts ? now.plusMinutes(lockDurationMinutes) : null;
            return new AttemptRecord(next, lock);
        });

        if (record.lockedUntil != null && record.lockedUntil.isAfter(now)) {
            throw new AuthException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too many failed login attempts. Try again later.",
                    0,
                    record.lockedUntil
            );
        }

        int remaining = Math.max(0, maxAttempts - record.attempts);
        throw new AuthException(
                HttpStatus.UNAUTHORIZED,
                "Invalid credentials. Remaining attempts: " + remaining,
                remaining,
                null
        );
    }

    private record AttemptRecord(int attempts, LocalDateTime lockedUntil) {}
}