package com.r1tokk.backend.config;

import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.entities.UserGroup;
import com.r1tokk.backend.repositories.UserRepo;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DefaultAdminInitializerTest {

    @Mock
    private UserRepo userRepo;

    @Mock
    private PasswordEncoder passwordEncoder;

    private DefaultAdminInitializer initializer;

    @BeforeEach
    void setUp() {
        initializer = new DefaultAdminInitializer(userRepo, passwordEncoder);
        ReflectionTestUtils.setField(initializer, "adminUsername", "admin");
        ReflectionTestUtils.setField(initializer, "adminEmail", "admin@example.com");
    }

    @Test
    void skipsCreationWhenAdminAlreadyExists() {
        when(userRepo.findByEmail("admin@example.com"))
                .thenReturn(Optional.of(UserEntity.builder().email("admin@example.com").build()));

        initializer.run(new DefaultApplicationArguments());

        verify(userRepo, never()).save(any());
    }

    @Test
    void createsAdminWithConfiguredPassword() {
        ReflectionTestUtils.setField(initializer, "adminPassword", "ExplicitPass123!");
        when(userRepo.findByEmail("admin@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode("ExplicitPass123!")).thenReturn("hashed-explicit");

        initializer.run(new DefaultApplicationArguments());

        ArgumentCaptor<UserEntity> captor = ArgumentCaptor.forClass(UserEntity.class);
        verify(userRepo).save(captor.capture());
        UserEntity saved = captor.getValue();
        assertEquals("admin", saved.getUsername());
        assertEquals("admin@example.com", saved.getEmail());
        assertEquals("hashed-explicit", saved.getPasswordHash());
        assertEquals(UserGroup.ADMIN, saved.getUserGroup());
        assertEquals(0, saved.getFailedLoginAttempts());
    }

    @Test
    void generatesRandomPasswordWhenEnvPasswordBlankAndHandlesConcurrentRace() {
        ReflectionTestUtils.setField(initializer, "adminPassword", "   ");
        when(userRepo.findByEmail("admin@example.com")).thenReturn(Optional.empty());
        when(passwordEncoder.encode(anyString())).thenAnswer(inv -> "hashed:" + inv.getArgument(0, String.class));
        when(userRepo.save(any())).thenThrow(new DataIntegrityViolationException("duplicate key"));

        assertDoesNotThrow(() -> initializer.run(new DefaultApplicationArguments()));

        ArgumentCaptor<String> rawPwCaptor = ArgumentCaptor.forClass(String.class);
        verify(passwordEncoder).encode(rawPwCaptor.capture());
        assertEquals(20, rawPwCaptor.getValue().length());
    }
}
