package com.r1tokk.backend.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class AuthErrorDto {
    private String message;
    private Integer remainingAttempts;
    private String lockedUntil;
    private Long retryAfterSeconds;
}