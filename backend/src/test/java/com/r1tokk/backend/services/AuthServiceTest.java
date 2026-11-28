package com.r1tokk.backend.services;

import com.r1tokk.backend.dto.AuthResponseDto;
import com.r1tokk.backend.dto.LoginRequestDto;
import com.r1tokk.backend.dto.RegisterRequestDto;
import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.entities.UserGroup;
import com.r1tokk.backend.exceptions.AuthException;
import com.r1tokk.backend.repositories.UserRepo;
import com.r1tokk.backend.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepo userRepo;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private JwtService jwtService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        authService = new AuthService(userRepo, passwordEncoder, jwtService);
        ReflectionTestUtils.setField(authService, "maxAttempts", 3);
        ReflectionTestUtils.setField(authService, "lockDurationMinutes", 15);
        lenient().when(jwtService.getExpirationMs()).thenReturn(86_400_000L);
    }

    @Test
    void loginSuccessResetsFailedAttemptsAndReturnsToken() {
        UserEntity user = UserEntity.builder()
                .userId(UUID.randomUUID())
                .username("dmytro")
                .email("dmytro@example.com")
                .passwordHash("hashed")
                .userGroup(UserGroup.ADMIN)
                .failedLoginAttempts(2)
                .lockedUntil(null)
                .build();

        when(userRepo.findByEmail("dmytro")).thenReturn(Optional.empty());
        when(userRepo.findByUsername("dmytro")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret123", "hashed")).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("jwt-token");

        LoginRequestDto req = new LoginRequestDto();
        req.setIdentifier(" dmytro ");
        req.setPassword("secret123");

        AuthResponseDto resp = authService.login(req, "127.0.0.1");

        assertEquals("jwt-token", resp.getToken());
        assertEquals("Bearer", resp.getTokenType());
        assertEquals(UserGroup.ADMIN, resp.getUser().getUserGroup());
        assertEquals(0, user.getFailedLoginAttempts());
        assertNull(user.getLockedUntil());
        verify(userRepo).save(user);
    }

    @Test
    void loginSucceedsAfterLockoutHasExpired() {
        UserEntity user = UserEntity.builder()
                .userId(UUID.randomUUID())
                .username("expiredlock")
                .email("exp@example.com")
                .passwordHash("hashed")
                .userGroup(UserGroup.USER)
                .failedLoginAttempts(3)
                .lockedUntil(LocalDateTime.now().minusMinutes(1))
                .build();

        when(userRepo.findByEmail("exp@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("secret123", "hashed")).thenReturn(true);
        when(jwtService.generateToken(user)).thenReturn("jwt-unlocked");

        LoginRequestDto req = new LoginRequestDto();
        req.setIdentifier("exp@example.com");
        req.setPassword("secret123");

        AuthResponseDto resp = authService.login(req, "127.0.0.1");
        assertEquals("jwt-unlocked", resp.getToken());
        assertEquals(0, user.getFailedLoginAttempts());
        assertNull(user.getLockedUntil());
    }

    @Test
    void loginRejectsBlankFields() {
        LoginRequestDto req = new LoginRequestDto();
        req.setIdentifier(" ");
        req.setPassword("secret");

        AuthException ex = assertThrows(AuthException.class, () -> authService.login(req, "127.0.0.1"));
        assertEquals(HttpStatus.BAD_REQUEST, ex.getStatus());
    }

    @Test
    void loginIncrementsAttemptsAndLocksAccountAtMaxAttempts() {
        UserEntity user = UserEntity.builder()
                .userId(UUID.randomUUID())
                .username("user1")
                .email("u1@example.com")
                .passwordHash("hashed")
                .userGroup(UserGroup.USER)
                .failedLoginAttempts(1)
                .build();

        when(userRepo.findByEmail("u1@example.com")).thenReturn(Optional.of(user));
        when(passwordEncoder.matches("wrong", "hashed")).thenReturn(false);

        LoginRequestDto req = new LoginRequestDto();
        req.setIdentifier("u1@example.com");
        req.setPassword("wrong");

        // Attempt 2 of 3 -> 401 with 1 remaining attempt
        AuthException ex1 = assertThrows(AuthException.class, () -> authService.login(req, "10.0.0.1"));
        assertEquals(HttpStatus.UNAUTHORIZED, ex1.getStatus());
        assertEquals(1, ex1.getRemainingAttempts());
        assertNull(user.getLockedUntil());

        // Attempt 3 of 3 -> 429 account locked
        AuthException ex2 = assertThrows(AuthException.class, () -> authService.login(req, "10.0.0.1"));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex2.getStatus());
        assertEquals(0, ex2.getRemainingAttempts());
        assertNotNull(user.getLockedUntil());

        // Subsequent attempt while still locked -> 429 without checking password
        AuthException ex3 = assertThrows(AuthException.class, () -> authService.login(req, "10.0.0.1"));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, ex3.getStatus());
    }

    @Test
    void loginRateLimitsUnknownIdentifiersByClientIp() {
        when(userRepo.findByEmail("ghost")).thenReturn(Optional.empty());
        when(userRepo.findByUsername("ghost")).thenReturn(Optional.empty());

        LoginRequestDto req = new LoginRequestDto();
        req.setIdentifier("ghost");
        req.setPassword("pw");

        AuthException e1 = assertThrows(AuthException.class, () -> authService.login(req, "192.168.1.50"));
        assertEquals(HttpStatus.UNAUTHORIZED, e1.getStatus());
        assertEquals(2, e1.getRemainingAttempts());

        AuthException e2 = assertThrows(AuthException.class, () -> authService.login(req, "192.168.1.50"));
        assertEquals(HttpStatus.UNAUTHORIZED, e2.getStatus());
        assertEquals(1, e2.getRemainingAttempts());

        AuthException e3 = assertThrows(AuthException.class, () -> authService.login(req, "192.168.1.50"));
        assertEquals(HttpStatus.TOO_MANY_REQUESTS, e3.getStatus());
        assertEquals(0, e3.getRemainingAttempts());
        assertNotNull(e3.getLockedUntil());
    }

    @Test
    void registerCreatesNormalizedUserAndRejectsInvalidOrDuplicateInputs() {
        RegisterRequestDto shortPw = new RegisterRequestDto();
        shortPw.setUsername("bob");
        shortPw.setEmail("bob@example.com");
        shortPw.setPassword("12345");
        AuthException badReq = assertThrows(AuthException.class, () -> authService.register(shortPw));
        assertEquals(HttpStatus.BAD_REQUEST, badReq.getStatus());

        RegisterRequestDto valid = new RegisterRequestDto();
        valid.setUsername("  bob  ");
        valid.setEmail("  Bob@Example.COM ");
        valid.setPassword("secret123");

        when(userRepo.findByEmail("bob@example.com")).thenReturn(Optional.of(new UserEntity()));
        AuthException dupEmail = assertThrows(AuthException.class, () -> authService.register(valid));
        assertEquals(HttpStatus.CONFLICT, dupEmail.getStatus());

        when(userRepo.findByEmail("bob@example.com")).thenReturn(Optional.empty());
        when(userRepo.findByUsername("bob")).thenReturn(Optional.of(new UserEntity()));
        AuthException dupUser = assertThrows(AuthException.class, () -> authService.register(valid));
        assertEquals(HttpStatus.CONFLICT, dupUser.getStatus());

        when(userRepo.findByUsername("bob")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("secret123")).thenReturn("encoded-pw");
        when(userRepo.save(any(UserEntity.class))).thenAnswer(inv -> {
            UserEntity u = inv.getArgument(0);
            u.setUserId(UUID.randomUUID());
            return u;
        });
        when(jwtService.generateToken(any(UserEntity.class))).thenReturn("new-user-jwt");

        AuthResponseDto resp = authService.register(valid);
        assertEquals("new-user-jwt", resp.getToken());
        assertEquals("bob", resp.getUser().getUsername());
        assertEquals("bob@example.com", resp.getUser().getEmail());
        assertEquals(UserGroup.USER, resp.getUser().getUserGroup());
    }
}
