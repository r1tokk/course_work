package com.r1tokk.backend.config;

import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.entities.UserGroup;
import com.r1tokk.backend.repositories.UserRepo;
import com.r1tokk.backend.security.JwtAuthenticationFilter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class SecurityConfigTest {

    @Mock
    private JwtAuthenticationFilter jwtAuthenticationFilter;

    @Mock
    private UserRepo userRepo;

    @Test
    void passwordEncoderAndUserDetailsServiceWorkAsExpected() {
        SecurityConfig config = new SecurityConfig(jwtAuthenticationFilter);

        PasswordEncoder encoder = config.passwordEncoder();
        String hash = encoder.encode("my-secret");
        assertTrue(encoder.matches("my-secret", hash));

        UserEntity admin = UserEntity.builder()
                .username("admin")
                .email("admin@example.com")
                .passwordHash(hash)
                .userGroup(UserGroup.ADMIN)
                .build();

        when(userRepo.findByEmail("admin")).thenReturn(Optional.empty());
        when(userRepo.findByUsername("admin")).thenReturn(Optional.of(admin));
        when(userRepo.findByEmail("missing")).thenReturn(Optional.empty());
        when(userRepo.findByUsername("missing")).thenReturn(Optional.empty());

        UserDetailsService uds = config.userDetailsService(userRepo);
        UserDetails details = uds.loadUserByUsername("admin");
        assertEquals("admin@example.com", details.getUsername());
        assertTrue(details.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())));

        assertThrows(UsernameNotFoundException.class, () -> uds.loadUserByUsername("missing"));
    }
}
