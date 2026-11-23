package com.r1tokk.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BenchmarkResultDto {
    private BenchmarkScenario scenario;
    private String description;
    private String tableName;
    private String sql;
    private int iterations;

    private String indexName;
    private String indexType;
    private Long indexSizeBytes;
    private String indexSizePretty;
    private String tableSizePretty;

    private BenchmarkPhaseResultDto withIndex;
    private BenchmarkPhaseResultDto withoutIndex;

    private Double avgSpeedupFactor;
    private Double dbSpeedupFactor;
    private boolean restoredToDefaultState;

    private LocalDateTime executedAt;
}