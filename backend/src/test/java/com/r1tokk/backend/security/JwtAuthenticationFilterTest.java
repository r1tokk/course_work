package com.r1tokk.backend.security;

import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.entities.UserGroup;
import com.r1tokk.backend.repositories.UserRepo;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtAuthenticationFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private UserRepo userRepo;

    @Mock
    private FilterChain filterChain;

    private JwtAuthenticationFilter filter;

    @BeforeEach
    void setUp() {
        SecurityContextHolder.clearContext();
        filter = new JwtAuthenticationFilter(jwtService, userRepo);
    }

    @AfterEach
    void tearDown() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void validBearerTokenPopulatesSecurityContextWithRoleAuthority() throws Exception {
        UUID userId = UUID.randomUUID();
        UserEntity admin = UserEntity.builder()
                .userId(userId)
                .email("admin@example.com")
                .userGroup(UserGroup.ADMIN)
                .build();

        when(jwtService.parseAndValidate("valid-jwt"))
                .thenReturn(Optional.of(new JwtService.JwtClaims(userId, UserGroup.ADMIN)));
        when(userRepo.findById(userId)).thenReturn(Optional.of(admin));

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer valid-jwt");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(auth);
        assertEquals(admin, auth.getPrincipal());
        assertTrue(auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority())));
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void invalidBearerTokenClearsExistingSecurityContext() throws Exception {
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken("stale", null, List.of())
        );
        when(jwtService.parseAndValidate("bad-jwt")).thenReturn(Optional.empty());

        MockHttpServletRequest request = new MockHttpServletRequest();
        request.addHeader("Authorization", "Bearer bad-jwt");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void missingHeaderOrDeletedUserLeavesContextUnauthenticated() throws Exception {
        MockHttpServletRequest noHeaderReq = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(noHeaderReq, response, filterChain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());

        UUID missingId = UUID.randomUUID();
        when(jwtService.parseAndValidate("orphan-jwt"))
                .thenReturn(Optional.of(new JwtService.JwtClaims(missingId, UserGroup.USER)));
        when(userRepo.findById(missingId)).thenReturn(Optional.empty());

        MockHttpServletRequest orphanReq = new MockHttpServletRequest();
        orphanReq.addHeader("Authorization", "Bearer orphan-jwt");

        filter.doFilter(orphanReq, response, filterChain);
        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(filterChain, times(2)).doFilter(any(), eq(response));
    }
}
