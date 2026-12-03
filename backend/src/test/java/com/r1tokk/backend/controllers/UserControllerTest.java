package com.r1tokk.backend.controllers;

import com.r1tokk.backend.dto.CreateUserRequestDto;
import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.entities.UserGroup;
import com.r1tokk.backend.exceptions.GlobalExceptionHandler;
import com.r1tokk.backend.services.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class UserControllerTest {

    @Mock
    private UserService userService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new UserController(userService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    @Test
    void createGetAndSearchUserEndpointsReturnExpectedUsers() throws Exception {
        UUID id = UUID.randomUUID();
        UserEntity user = UserEntity.builder()
                .userId(id)
                .username("bob")
                .email("bob@example.com")
                .userGroup(UserGroup.ADMIN)
                .build();

        when(userService.createUser(any(CreateUserRequestDto.class))).thenReturn(user);
        when(userService.getUserById(id)).thenReturn(user);
        when(userService.getUserByEmail("bob@example.com")).thenReturn(user);
        when(userService.getUserByUsername("bob")).thenReturn(user);
        when(userService.searchUsersByEmail("bob@")).thenReturn(List.of(user));
        when(userService.searchUsersByUsername("bo")).thenReturn(List.of(user));

        mockMvc.perform(post("/api/v1/users")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"bob\",\"email\":\"bob@example.com\",\"password\":\"secret123\",\"userGroup\":\"ADMIN\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value("bob"))
                .andExpect(jsonPath("$.userGroup").value("ADMIN"));

        mockMvc.perform(get("/api/v1/users/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("bob"));

        mockMvc.perform(get("/api/v1/users/by-email").param("email", "bob@example.com"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("bob@example.com"));

        mockMvc.perform(get("/api/v1/users/by-username").param("username", "bob"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("bob"));

        mockMvc.perform(get("/api/v1/users/search").param("email", "bob@"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].email").value("bob@example.com"));

        mockMvc.perform(get("/api/v1/users/search").param("username", "bo"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("bob"));
    }
}
