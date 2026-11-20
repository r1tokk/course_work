package com.r1tokk.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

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
    private long rowsMatched;

    private double minTimeMs;
    private double maxTimeMs;
    private double avgTimeMs;
    private double totalTimeMs;
    private List<Double> runsMs;

    private Double dbPlanningTimeMs;
    private Double dbExecutionTimeMs;
    private List<String> explainPlan;

    private LocalDateTime executedAt;
}