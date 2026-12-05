package com.r1tokk.backend.exceptions;

import com.r1tokk.backend.dto.AuthErrorDto;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Duration;
import java.time.LocalDateTime;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(AuthException.class)
    public ResponseEntity<AuthErrorDto> handleAuthException(AuthException ex) {
        String lockedUntilStr = null;
        Long retryAfter = null;

        if (ex.getLockedUntil() != null) {
            lockedUntilStr = ex.getLockedUntil().toString();
            retryAfter = Math.max(0, Duration.between(LocalDateTime.now(), ex.getLockedUntil()).getSeconds());
        }

        AuthErrorDto body = AuthErrorDto.builder()
                .message(ex.getMessage())
                .remainingAttempts(ex.getRemainingAttempts())
                .lockedUntil(lockedUntilStr)
                .retryAfterSeconds(retryAfter)
                .build();

        return ResponseEntity.status(ex.getStatus()).body(body);
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<AuthErrorDto> handleIllegalArgument(IllegalArgumentException ex) {
        AuthErrorDto body = AuthErrorDto.builder()
                .message(ex.getMessage())
                .build();
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
    }
}