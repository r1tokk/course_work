package com.r1tokk.backend.controllers;

import com.r1tokk.backend.dto.CreateUserRequestDto;
import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.services.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping
    public ResponseEntity<UserEntity> createUser(@RequestBody CreateUserRequestDto request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(userService.createUser(request));
    }

    @GetMapping("/search")
    public ResponseEntity<List<UserEntity>> searchUsers(
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String username
    ) {
        if (email != null && !email.isBlank()) {
            return ResponseEntity.ok(userService.searchUsersByEmail(email));
        }
        if (username != null && !username.isBlank()) {
            return ResponseEntity.ok(userService.searchUsersByUsername(username));
        }
        return ResponseEntity.ok(List.of());
    }

    @GetMapping("/by-email")
    public ResponseEntity<UserEntity> getUserByEmail(@RequestParam String email) {
        return ResponseEntity.ok(userService.getUserByEmail(email));
    }

    @GetMapping("/by-username")
    public ResponseEntity<UserEntity> getUserByUsername(@RequestParam String username) {
        return ResponseEntity.ok(userService.getUserByUsername(username));
    }

    @GetMapping("/{id}")
    public ResponseEntity<UserEntity> getUser(@PathVariable UUID id) {
        return ResponseEntity.ok(userService.getUserById(id));
    }
}
