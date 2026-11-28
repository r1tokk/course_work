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
    private String writeDescription;
    private String tableName;
    private BenchmarkMode mode;

    private String sql;
    private String readSql;
    private String writeSql;
    private int iterations;
    private int writeRows;

    private String indexName;
    private String indexType;
    private Long indexSizeBytes;
    private String indexSizePretty;
    private String tableSizePretty;

    private BenchmarkOperationResultDto readTest;
    private BenchmarkOperationResultDto writeTest;

    private BenchmarkPhaseResultDto withIndex;
    private BenchmarkPhaseResultDto withoutIndex;
    private Double avgSpeedupFactor;
    private Double dbSpeedupFactor;

    private BenchmarkPhaseResultDto writeWithIndex;
    private BenchmarkPhaseResultDto writeWithoutIndex;
    private Double writeAvgSlowdownFactor;
    private Double writeDbSlowdownFactor;
    private Double writeAvgOverheadPercent;
    private Double writeDbOverheadPercent;

    private boolean restoredToDefaultState;

    private LocalDateTime executedAt;
}
