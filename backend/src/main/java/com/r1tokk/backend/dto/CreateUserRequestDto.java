package com.r1tokk.backend.dto;

import com.r1tokk.backend.entities.UserGroup;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CreateUserRequestDto {
    private String username;
    private String email;
    private String password;
    private UserGroup userGroup;
}
