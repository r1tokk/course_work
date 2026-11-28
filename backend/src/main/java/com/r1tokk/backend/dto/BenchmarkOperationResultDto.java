package com.r1tokk.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BenchmarkOperationResultDto {
    private String operationType;
    private String description;
    private String sql;
    private int iterations;
    private Integer writeRows;

    private BenchmarkPhaseResultDto withoutIndex;
    private BenchmarkPhaseResultDto withIndex;

    private Double avgSpeedupFactor;
    private Double dbSpeedupFactor;

    private Double avgSlowdownFactor;
    private Double dbSlowdownFactor;
    private Double avgOverheadPercent;
    private Double dbOverheadPercent;
}
