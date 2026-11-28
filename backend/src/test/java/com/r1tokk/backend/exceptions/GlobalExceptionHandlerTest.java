package com.r1tokk.backend.exceptions;

import com.r1tokk.backend.dto.AuthErrorDto;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handlesUnauthorizedWithoutLockout() {
        AuthException ex = new AuthException(HttpStatus.UNAUTHORIZED, "Invalid credentials", 3, null);

        ResponseEntity<AuthErrorDto> response = handler.handleAuthException(ex);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Invalid credentials", response.getBody().getMessage());
        assertEquals(3, response.getBody().getRemainingAttempts());
        assertNull(response.getBody().getLockedUntil());
        assertNull(response.getBody().getRetryAfterSeconds());
    }

    @Test
    void handlesLockedAccountWithRetryAfterSeconds() {
        LocalDateTime lockUntil = LocalDateTime.now().plusMinutes(10);
        AuthException ex = new AuthException(HttpStatus.TOO_MANY_REQUESTS, "Locked", 0, lockUntil);

        ResponseEntity<AuthErrorDto> response = handler.handleAuthException(ex);

        assertEquals(HttpStatus.TOO_MANY_REQUESTS, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals("Locked", response.getBody().getMessage());
        assertEquals(0, response.getBody().getRemainingAttempts());
        assertEquals(lockUntil.toString(), response.getBody().getLockedUntil());
        assertNotNull(response.getBody().getRetryAfterSeconds());
        assertTrue(response.getBody().getRetryAfterSeconds() > 0);
    }
}
