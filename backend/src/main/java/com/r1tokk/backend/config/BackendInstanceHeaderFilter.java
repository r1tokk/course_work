package com.r1tokk.backend.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE)
public class BackendInstanceHeaderFilter extends OncePerRequestFilter {

    public static final String HEADER_NAME = "X-Backend-Server";

    private final String instanceName;

    public BackendInstanceHeaderFilter(@Value("${BACKEND_INSTANCE_NAME:}") String configuredInstanceName) {
        if (configuredInstanceName != null && !configuredInstanceName.isBlank()) {
            this.instanceName = configuredInstanceName.trim();
        } else {
            this.instanceName = resolveHostname();
        }
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        response.setHeader(HEADER_NAME, instanceName);
        filterChain.doFilter(request, response);
    }

    private static String resolveHostname() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException ex) {
            return "unknown";
        }
    }
}
