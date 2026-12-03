package com.r1tokk.backend.config;

import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class BackendInstanceHeaderFilterTest {

    @Mock
    private FilterChain filterChain;

    @Test
    void addsConfiguredInstanceNameHeaderToResponse() throws Exception {
        BackendInstanceHeaderFilter filter = new BackendInstanceHeaderFilter("backend-2");
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        assertEquals("backend-2", response.getHeader(BackendInstanceHeaderFilter.HEADER_NAME));
        verify(filterChain).doFilter(request, response);
    }

    @Test
    void fallsBackToHostnameWhenInstanceNameIsBlank() throws Exception {
        BackendInstanceHeaderFilter filter = new BackendInstanceHeaderFilter("");
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, filterChain);

        String header = response.getHeader(BackendInstanceHeaderFilter.HEADER_NAME);
        assertNotNull(header);
        assertFalse(header.isBlank());
        verify(filterChain).doFilter(request, response);
    }
}
