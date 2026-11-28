package com.r1tokk.backend.exceptions;

import lombok.Getter;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;

@Getter
public class AuthException extends RuntimeException {

    private final HttpStatus status;
    private final Integer remainingAttempts;
    private final LocalDateTime lockedUntil;

    public AuthException(HttpStatus status, String message) {
        this(status, message, null, null);
    }

    public AuthException(HttpStatus status, String message, Integer remainingAttempts, LocalDateTime lockedUntil) {
        super(message);
        this.status = status;
        this.remainingAttempts = remainingAttempts;
        this.lockedUntil = lockedUntil;
    }
}