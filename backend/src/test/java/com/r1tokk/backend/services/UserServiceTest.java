package com.r1tokk.backend.services;

import com.r1tokk.backend.dto.CreateUserRequestDto;
import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.entities.UserGroup;
import com.r1tokk.backend.exceptions.AuthException;
import com.r1tokk.backend.repositories.UserRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    @Mock
    private UserRepo userRepo;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UserService userService;

    @Test
    void createUserValidatesNormalizesAndSavesNewUserWithRole() {
        CreateUserRequestDto invalid = CreateUserRequestDto.builder()
                .username("bob")
                .email("bob@example.com")
                .password("123")
                .build();
        AuthException badReq = assertThrows(AuthException.class, () -> userService.createUser(invalid));
        assertEquals(HttpStatus.BAD_REQUEST, badReq.getStatus());

        CreateUserRequestDto req = CreateUserRequestDto.builder()
                .username("  newadmin ")
                .email(" NewAdmin@Example.com ")
                .password("secret123")
                .userGroup(UserGroup.ADMIN)
                .build();

        when(userRepo.findByEmailIgnoreCase("newadmin@example.com")).thenReturn(Optional.of(new UserEntity()));
        AuthException dupEmail = assertThrows(AuthException.class, () -> userService.createUser(req));
        assertEquals(HttpStatus.CONFLICT, dupEmail.getStatus());

        when(userRepo.findByEmailIgnoreCase("newadmin@example.com")).thenReturn(Optional.empty());
        when(userRepo.findByUsernameIgnoreCase("newadmin")).thenReturn(Optional.of(new UserEntity()));
        AuthException dupUser = assertThrows(AuthException.class, () -> userService.createUser(req));
        assertEquals(HttpStatus.CONFLICT, dupUser.getStatus());

        when(userRepo.findByUsernameIgnoreCase("newadmin")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("secret123")).thenReturn("hashed-secret");
        when(userRepo.save(any(UserEntity.class))).thenAnswer(inv -> {
            UserEntity saved = inv.getArgument(0);
            saved.setUserId(UUID.randomUUID());
            return saved;
        });

        UserEntity created = userService.createUser(req);
        assertNotNull(created.getUserId());
        assertEquals("newadmin", created.getUsername());
        assertEquals("newadmin@example.com", created.getEmail());
        assertEquals("hashed-secret", created.getPasswordHash());
        assertEquals(UserGroup.ADMIN, created.getUserGroup());
    }

    @Test
    void getUserByIdByEmailAndByUsernameReturnEntitiesOrThrowWhenMissing() {
        UUID id = UUID.randomUUID();
        UserEntity user = UserEntity.builder().userId(id).email("alice@example.com").username("alice").build();

        when(userRepo.findById(id)).thenReturn(Optional.of(user));
        when(userRepo.findByEmail("alice@example.com")).thenReturn(Optional.of(user));
        when(userRepo.findByUsernameIgnoreCase("alice")).thenReturn(Optional.of(user));

        assertEquals("alice", userService.getUserById(id).getUsername());
        assertEquals(id, userService.getUserByEmail("alice@example.com").getUserId());
        assertEquals(id, userService.getUserByUsername("alice").getUserId());

        UUID missingId = UUID.randomUUID();
        when(userRepo.findById(missingId)).thenReturn(Optional.empty());
        when(userRepo.findByEmail("nobody@example.com")).thenReturn(Optional.empty());
        when(userRepo.findByUsernameIgnoreCase("nobody")).thenReturn(Optional.empty());

        assertThrows(RuntimeException.class, () -> userService.getUserById(missingId));
        assertThrows(RuntimeException.class, () -> userService.getUserByEmail("nobody@example.com"));
        assertThrows(RuntimeException.class, () -> userService.getUserByUsername("nobody"));
    }

    @Test
    void searchUsersByEmailAndUsernamePrioritizeExactMatchAndDeduplicate() {
        UUID id1 = UUID.randomUUID();
        UUID id2 = UUID.randomUUID();
        UserEntity exact = UserEntity.builder().userId(id1).username("bob").email("bob@example.com").build();
        UserEntity partial = UserEntity.builder().userId(id2).username("bobby").email("bobby@example.com").build();

        when(userRepo.findByUsernameIgnoreCase("bob")).thenReturn(Optional.of(exact));
        when(userRepo.findTop50ByUsernameContainingIgnoreCaseOrderByUsernameAsc("bob"))
                .thenReturn(List.of(partial, exact));

        List<UserEntity> byUsername = userService.searchUsersByUsername(" bob ");
        assertEquals(2, byUsername.size());
        assertEquals(id1, byUsername.get(0).getUserId());
        assertEquals(id2, byUsername.get(1).getUserId());

        when(userRepo.findByEmailIgnoreCase("bob@example.com")).thenReturn(Optional.of(exact));
        when(userRepo.findTop50ByEmailContainingIgnoreCaseOrderByUsernameAsc("bob@example.com"))
                .thenReturn(List.of(exact));

        List<UserEntity> byEmail = userService.searchUsersByEmail("bob@example.com");
        assertEquals(1, byEmail.size());
        assertEquals(id1, byEmail.get(0).getUserId());

        assertTrue(userService.searchUsersByEmail(" ").isEmpty());
        assertTrue(userService.searchUsersByUsername(null).isEmpty());
    }
}
