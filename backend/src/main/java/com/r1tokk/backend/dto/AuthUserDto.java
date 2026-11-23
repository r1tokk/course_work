package com.r1tokk.backend.dto;

import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.entities.UserGroup;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthUserDto {
    private UUID userId;
    private String username;
    private String email;
    private UserGroup userGroup;
    private LocalDateTime createdAt;

    public static AuthUserDto from(UserEntity user) {
        return AuthUserDto.builder()
                .userId(user.getUserId())
                .username(user.getUsername())
                .email(user.getEmail())
                .userGroup(user.getUserGroup())
                .createdAt(user.getCreatedAt())
                .build();
    }
}