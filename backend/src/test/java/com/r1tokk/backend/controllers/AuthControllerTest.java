package com.r1tokk.backend.controllers;

import com.r1tokk.backend.dto.AuthResponseDto;
import com.r1tokk.backend.dto.AuthUserDto;
import com.r1tokk.backend.dto.LoginRequestDto;
import com.r1tokk.backend.dto.RegisterRequestDto;
import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.entities.UserGroup;
import com.r1tokk.backend.exceptions.AuthException;
import com.r1tokk.backend.exceptions.GlobalExceptionHandler;
import com.r1tokk.backend.services.AuthService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AuthControllerTest {

    @Mock
    private AuthService authService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        AuthController controller = new AuthController(authService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller)
                .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void loginExtractsForwardedClientIpAndReturnsToken() throws Exception {
        AuthResponseDto resp = AuthResponseDto.builder()
                .token("jwt-abc")
                .tokenType("Bearer")
                .expiresInMs(3600000L)
                .user(AuthUserDto.builder().username("admin").userGroup(UserGroup.ADMIN).build())
                .build();

        when(authService.login(any(LoginRequestDto.class), eq("203.0.113.5"))).thenReturn(resp);

        mockMvc.perform(post("/api/v1/auth/login")
                        .header("X-Forwarded-For", "203.0.113.5, 10.0.0.1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"admin\",\"password\":\"secret\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("jwt-abc"))
                .andExpect(jsonPath("$.user.userGroup").value("ADMIN"));

        verify(authService).login(any(LoginRequestDto.class), eq("203.0.113.5"));
    }

    @Test
    void loginMapsAuthExceptionThroughGlobalExceptionHandler() throws Exception {
        when(authService.login(any(LoginRequestDto.class), any()))
                .thenThrow(new AuthException(HttpStatus.UNAUTHORIZED, "Invalid credentials", 4, null));

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"identifier\":\"admin\",\"password\":\"bad\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.message").value("Invalid credentials"))
                .andExpect(jsonPath("$.remainingAttempts").value(4));
    }

    @Test
    void registerAndMeEndpointsReturnExpectedPayloads() throws Exception {
        UUID userId = UUID.randomUUID();
        AuthResponseDto regResp = AuthResponseDto.builder()
                .token("new-jwt")
                .tokenType("Bearer")
                .expiresInMs(3600000L)
                .user(AuthUserDto.builder().userId(userId).username("lena").email("lena@example.com").userGroup(UserGroup.USER).build())
                .build();

        when(authService.register(any(RegisterRequestDto.class))).thenReturn(regResp);

        mockMvc.perform(post("/api/v1/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"lena\",\"email\":\"lena@example.com\",\"password\":\"secret123\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").value("new-jwt"))
                .andExpect(jsonPath("$.user.username").value("lena"));

        UserEntity principal = UserEntity.builder()
                .userId(userId)
                .username("lena")
                .email("lena@example.com")
                .userGroup(UserGroup.USER)
                .build();
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(principal, null, List.of())
        );

        mockMvc.perform(get("/api/v1/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("lena"))
                .andExpect(jsonPath("$.email").value("lena@example.com"));
    }
}
