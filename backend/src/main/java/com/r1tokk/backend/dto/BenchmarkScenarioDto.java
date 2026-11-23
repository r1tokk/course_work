package com.r1tokk.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BenchmarkScenarioDto {
    private String scenario;
    private String description;
    private String tableName;
    private String sqlTemplate;
    private String indexName;
    private String indexType;
}