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
    private String writeDescription;
    private String tableName;
    private String sqlTemplate;
    private String readSqlTemplate;
    private String writeSqlTemplate;
    private String indexName;
    private String indexType;
}
