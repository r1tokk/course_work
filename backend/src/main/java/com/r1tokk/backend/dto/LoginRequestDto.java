package com.r1tokk.backend.dto;

import lombok.Data;

@Data
public class LoginRequestDto {
    private String identifier; // email or username
    private String password;
}