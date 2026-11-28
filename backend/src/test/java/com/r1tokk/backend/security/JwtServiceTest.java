package com.r1tokk.backend.security;

import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.entities.UserGroup;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "super-secret-jwt-key-for-unit-testing-123456";

    @Test
    void generateAndValidateTokenRoundTripSucceeds() {
        JwtService jwtService = new JwtService(SECRET, 3_600_000L);
        UUID userId = UUID.randomUUID();
        UserEntity admin = UserEntity.builder()
                .userId(userId)
                .username("admin")
                .email("admin@example.com")
                .userGroup(UserGroup.ADMIN)
                .build();

        String token = jwtService.generateToken(admin);
        assertNotNull(token);
        assertEquals(3_600_000L, jwtService.getExpirationMs());

        Optional<JwtService.JwtClaims> claims = jwtService.parseAndValidate(token);
        assertTrue(claims.isPresent());
        assertEquals(userId, claims.get().userId());
        assertEquals(UserGroup.ADMIN, claims.get().userGroup());
    }

    @Test
    void parseAndValidateRejectsBlankMalformedTamperedOrWrongSecretTokens() {
        JwtService jwtService = new JwtService(SECRET, 3_600_000L);
        JwtService otherSecretService = new JwtService("different-secret-key-9876543210", 3_600_000L);

        UserEntity user = UserEntity.builder()
                .userId(UUID.randomUUID())
                .userGroup(UserGroup.USER)
                .build();
        String validToken = jwtService.generateToken(user);

        assertTrue(jwtService.parseAndValidate(null).isEmpty());
        assertTrue(jwtService.parseAndValidate("   ").isEmpty());
        assertTrue(jwtService.parseAndValidate("only.two").isEmpty());
        assertTrue(jwtService.parseAndValidate(validToken + "tampered").isEmpty());
        assertTrue(otherSecretService.parseAndValidate(validToken).isEmpty());
    }

    @Test
    void parseAndValidateRejectsExpiredToken() {
        JwtService expiredJwtService = new JwtService(SECRET, -5_000L);
        UserEntity user = UserEntity.builder()
                .userId(UUID.randomUUID())
                .userGroup(UserGroup.USER)
                .build();

        String expiredToken = expiredJwtService.generateToken(user);
        assertTrue(expiredJwtService.parseAndValidate(expiredToken).isEmpty());
    }
}
