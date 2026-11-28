package com.r1tokk.backend.services;

import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.repositories.UserRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepo userRepo;

    @InjectMocks
    private UserService userService;

    @Test
    void getUserByIdAndByEmailReturnEntitiesOrThrowWhenMissing() {
        UUID id = UUID.randomUUID();
        UserEntity user = UserEntity.builder().userId(id).email("alice@example.com").username("alice").build();

        when(userRepo.findById(id)).thenReturn(Optional.of(user));
        when(userRepo.findByEmail("alice@example.com")).thenReturn(Optional.of(user));

        assertEquals("alice", userService.getUserById(id).getUsername());
        assertEquals(id, userService.getUserByEmail("alice@example.com").getUserId());

        UUID missingId = UUID.randomUUID();
        when(userRepo.findById(missingId)).thenReturn(Optional.empty());
        when(userRepo.findByEmail("nobody@example.com")).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> userService.getUserById(missingId));
        assertThrows(RuntimeException.class, () -> userService.getUserByEmail("nobody@example.com"));
    }
}
