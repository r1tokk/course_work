package com.r1tokk.backend.dto;

import java.time.Instant;

public record ServerInfoDto(
        String instanceName,
        String hostname,
        int port,
        boolean initIndexesOnStartup,
        String javaVersion,
        Instant startedAt,
        long uptimeSeconds
) {
}
