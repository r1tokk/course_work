package com.r1tokk.backend.services;

import com.r1tokk.backend.dto.IndexInfoDto;
import com.r1tokk.backend.dto.ManagedIndex;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class IndexManagementService {

    private final JdbcTemplate jdbcTemplate;

    public void ensureAllIndexesExist() {
        Set<String> tablesToAnalyze = new HashSet<>();

        for (ManagedIndex index : ManagedIndex.values()) {
            if (!indexExists(index.getIndexName())) {
                log.info("Creating missing default index: {} ({}) on {}",
                        index.getIndexName(), index.getIndexType(), index.getTableName());
                jdbcTemplate.execute(index.getCreateSql());
                tablesToAnalyze.add(index.getTableName());
            }
        }

        for (String table : tablesToAnalyze) {
            log.info("Running ANALYZE on table: {}", table);
            jdbcTemplate.execute("ANALYZE " + table);
        }
    }

    public void ensureIndexExists(ManagedIndex index) {
        if (index == null) return;
        if (!indexExists(index.getIndexName())) {
            log.info("Restoring missing default index: {} on {}", index.getIndexName(), index.getTableName());
            jdbcTemplate.execute(index.getCreateSql());
            jdbcTemplate.execute("ANALYZE " + index.getTableName());
        }
    }

    public boolean indexExists(String indexName) {
        Boolean exists = jdbcTemplate.queryForObject(
                "SELECT EXISTS (SELECT 1 FROM pg_indexes WHERE schemaname = 'public' AND indexname = ?)",
                Boolean.class,
                indexName
        );
        return Boolean.TRUE.equals(exists);
    }

    public IndexInfoDto getIndexStatus(ManagedIndex index) {
        boolean exists = indexExists(index.getIndexName());
        Long indexSizeBytes = exists ? getRelationSizeBytes(index.getIndexName()) : null;
        String indexSizePretty = exists ? getRelationSizePretty(index.getIndexName()) : null;
        Long tableSizeBytes = getRelationSizeBytes(index.getTableName());
        String tableSizePretty = getRelationSizePretty(index.getTableName());

        return IndexInfoDto.builder()
                .id(index.name())
                .indexName(index.getIndexName())
                .tableName(index.getTableName())
                .indexType(index.getIndexType())
                .description(index.getDescription())
                .exists(exists)
                .indexSizeBytes(indexSizeBytes)
                .indexSizePretty(indexSizePretty)
                .tableSizeBytes(tableSizeBytes)
                .tableSizePretty(tableSizePretty)
                .createSql(index.getCreateSql())
                .build();
    }

    public List<IndexInfoDto> getAllIndexesStatus() {
        return Arrays.stream(ManagedIndex.values())
                .map(this::getIndexStatus)
                .toList();
    }

    private Long getRelationSizeBytes(String relationName) {
        return jdbcTemplate.queryForObject(
                "SELECT pg_relation_size(to_regclass(?))",
                Long.class,
                relationName
        );
    }

    private String getRelationSizePretty(String relationName) {
        return jdbcTemplate.queryForObject(
                "SELECT pg_size_pretty(pg_relation_size(to_regclass(?)))",
                String.class,
                relationName
        );
    }
}