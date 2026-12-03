package com.r1tokk.backend.controllers;

import com.r1tokk.backend.dto.ServerInfoDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.management.ManagementFactory;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.time.Instant;

@RestController
@RequestMapping("/api/v1/admin")
public class AdminController {

    private final String configuredInstanceName;
    private final int serverPort;
    private final boolean initIndexesOnStartup;
    private final Instant startedAt;

    public AdminController(
            @Value("${BACKEND_INSTANCE_NAME:}") String configuredInstanceName,
            @Value("${server.port:8080}") int serverPort,
            @Value("${benchmark.indexes.init-on-startup:true}") boolean initIndexesOnStartup
    ) {
        this.configuredInstanceName = configuredInstanceName;
        this.serverPort = serverPort;
        this.initIndexesOnStartup = initIndexesOnStartup;
        this.startedAt = Instant.now();
    }

    @GetMapping("/server-info")
    public ResponseEntity<ServerInfoDto> getServerInfo() {
        String hostname = resolveHostname();
        String instanceName = (configuredInstanceName != null && !configuredInstanceName.isBlank())
                ? configuredInstanceName.trim()
                : hostname;
        long uptimeSeconds = ManagementFactory.getRuntimeMXBean().getUptime() / 1000L;

        ServerInfoDto info = new ServerInfoDto(
                instanceName,
                hostname,
                serverPort,
                initIndexesOnStartup,
                System.getProperty("java.version"),
                startedAt,
                uptimeSeconds
        );
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(info);
    }

    private String resolveHostname() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (UnknownHostException ex) {
            return "unknown";
        }
    }
}
