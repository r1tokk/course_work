package com.r1tokk.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IndexInfoDto {
    private String id;
    private String indexName;
    private String tableName;
    private String indexType;
    private String description;
    private boolean exists;
    private Long indexSizeBytes;
    private String indexSizePretty;
    private Long tableSizeBytes;
    private String tableSizePretty;
    private String createSql;
}