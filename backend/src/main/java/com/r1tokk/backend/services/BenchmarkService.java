package com.r1tokk.backend.services;

import com.r1tokk.backend.dto.BenchmarkPhaseResultDto;
import com.r1tokk.backend.dto.BenchmarkResultDto;
import com.r1tokk.backend.dto.BenchmarkScenario;
import com.r1tokk.backend.dto.BenchmarkScenarioDto;
import com.r1tokk.backend.dto.IndexInfoDto;
import com.r1tokk.backend.dto.ManagedIndex;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.util.StopWatch;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class BenchmarkService {

    private final JdbcTemplate jdbcTemplate;
    private final IndexManagementService indexManagementService;
    private final PlatformTransactionManager transactionManager;

    private final ReentrantLock benchmarkLock = new ReentrantLock();

    private static final Pattern PLANNING_TIME_PATTERN = Pattern.compile("Planning Time:\\s+([0-9.]+)\\s+ms");
    private static final Pattern EXECUTION_TIME_PATTERN = Pattern.compile("Execution Time:\\s+([0-9.]+)\\s+ms");

    public List<BenchmarkScenarioDto> getAvailableScenarios() {
        return Arrays.stream(BenchmarkScenario.values())
                .map(s -> BenchmarkScenarioDto.builder()
                        .scenario(s.name())
                        .description(s.getDescription())
                        .tableName(s.getTableName())
                        .sqlTemplate(s.getSqlTemplate())
                        .indexName(s.getManagedIndex().getIndexName())
                        .indexType(s.getManagedIndex().getIndexType())
                        .build())
                .toList();
    }

    public BenchmarkResultDto runScenario(
            BenchmarkScenario scenario,
            int iterations,
            boolean includeExplain,
            Integer documentId,
            String searchTerm,
            String ftsQuery,
            String jsonFilter,
            LocalDateTime start,
            LocalDateTime end
    ) {
        int safeIterations = Math.max(1, Math.min(iterations, 50));

        return switch (scenario) {
            case COMPOSITE_BTREE -> {
                int targetDocId = documentId != null ? documentId : 100;
                yield executeComparison(scenario, safeIterations, includeExplain, false, targetDocId);
            }
            case HASH_EXACT_MATCH -> {
                String term = (searchTerm != null && !searchTerm.isBlank()) ? searchTerm : "PostgreSQL";
                yield executeComparison(scenario, safeIterations, includeExplain, true, term);
            }
            case GIN_FTS -> {
                String rawQuery = (ftsQuery != null && !ftsQuery.isBlank()) ? ftsQuery : "курсова & бази";
                String formatted = formatTsQuery(rawQuery);
                yield executeComparison(scenario, safeIterations, includeExplain, false, formatted);
            }
            case LIKE_FTS_BASELINE -> {
                String raw = (ftsQuery != null && !ftsQuery.isBlank()) ? ftsQuery : "курсова";
                String pattern = raw.contains("%") ? raw : "%" + raw + "%";
                yield executeComparison(scenario, safeIterations, includeExplain, false, pattern);
            }
            case GIN_JSONB -> {
                String json = (jsonFilter != null && !jsonFilter.isBlank())
                        ? jsonFilter
                        : "{\"status\": \"published\"}";
                yield executeComparison(scenario, safeIterations, includeExplain, false, json);
            }
            case BRIN_TIME_RANGE -> {
                LocalDateTime from = start != null ? start : LocalDateTime.of(2026, 1, 1, 0, 0, 0);
                LocalDateTime to = end != null ? end : LocalDateTime.of(2026, 1, 7, 0, 0, 0);
                yield executeComparison(
                        scenario,
                        safeIterations,
                        includeExplain,
                        false,
                        Timestamp.valueOf(from),
                        Timestamp.valueOf(to)
                );
            }
            case PARTIAL_PDF -> {
                int pdfDocId = documentId != null ? documentId : 21;
                yield executeComparison(scenario, safeIterations, includeExplain, false, pdfDocId);
            }
        };
    }

    public List<BenchmarkResultDto> runAllScenarios(int iterations, boolean includeExplain) {
        List<BenchmarkResultDto> results = new ArrayList<>();
        for (BenchmarkScenario scenario : BenchmarkScenario.values()) {
            results.add(runScenario(scenario, iterations, includeExplain, null, null, null, null, null, null));
        }
        return results;
    }

    private BenchmarkResultDto executeComparison(
            BenchmarkScenario scenario,
            int iterations,
            boolean includeExplain,
            boolean isScalarCountQuery,
            Object... args
    ) {
        ManagedIndex managedIndex = scenario.getManagedIndex();

        benchmarkLock.lock();
        try {
            indexManagementService.ensureIndexExists(managedIndex);

            IndexInfoDto indexInfo = indexManagementService.getIndexStatus(managedIndex);
            TransactionTemplate readOnlyTx = new TransactionTemplate(transactionManager);
            readOnlyTx.setReadOnly(true);
            readOnlyTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

            BenchmarkPhaseResultDto withIndexResult = readOnlyTx.execute(status ->
                    runTimedPhase(scenario, true, iterations, includeExplain, isScalarCountQuery, args)
            );

            TransactionTemplate rollbackTx = new TransactionTemplate(transactionManager);
            rollbackTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

            BenchmarkPhaseResultDto withoutIndexResult = rollbackTx.execute(status -> {
                try {
                    jdbcTemplate.execute("DROP INDEX IF EXISTS " + managedIndex.getIndexName());
                    return runTimedPhase(scenario, false, iterations, includeExplain, isScalarCountQuery, args);
                } finally {
                    status.setRollbackOnly();
                }
            });

            boolean restored = indexManagementService.indexExists(managedIndex.getIndexName());

            Double avgSpeedup = calculateSpeedup(
                    withoutIndexResult != null ? withoutIndexResult.getAvgTimeMs() : null,
                    withIndexResult != null ? withIndexResult.getAvgTimeMs() : null
            );
            Double dbSpeedup = calculateSpeedup(
                    withoutIndexResult != null ? withoutIndexResult.getDbExecutionTimeMs() : null,
                    withIndexResult != null ? withIndexResult.getDbExecutionTimeMs() : null
            );

            return BenchmarkResultDto.builder()
                    .scenario(scenario)
                    .description(scenario.getDescription())
                    .tableName(scenario.getTableName())
                    .sql(scenario.getSqlTemplate())
                    .iterations(iterations)
                    .indexName(managedIndex.getIndexName())
                    .indexType(managedIndex.getIndexType())
                    .indexSizeBytes(indexInfo.getIndexSizeBytes())
                    .indexSizePretty(indexInfo.getIndexSizePretty())
                    .tableSizePretty(indexInfo.getTableSizePretty())
                    .withIndex(withIndexResult)
                    .withoutIndex(withoutIndexResult)
                    .avgSpeedupFactor(avgSpeedup)
                    .dbSpeedupFactor(dbSpeedup)
                    .restoredToDefaultState(restored)
                    .executedAt(LocalDateTime.now())
                    .build();
        } finally {
            benchmarkLock.unlock();
        }
    }

    private BenchmarkPhaseResultDto runTimedPhase(
            BenchmarkScenario scenario,
            boolean indexed,
            int iterations,
            boolean includeExplain,
            boolean isScalarCountQuery,
            Object... args
    ) {
        String sql = scenario.getSqlTemplate();
        StopWatch stopWatch = new StopWatch(scenario.name() + (indexed ? "-indexed" : "-unindexed"));
        List<Double> runsMs = new ArrayList<>(iterations);
        long rowsMatched = 0;

        for (int i = 1; i <= iterations; i++) {
            stopWatch.start("run-" + i);
            rowsMatched = runQuery(sql, isScalarCountQuery, args);
            stopWatch.stop();

            double durationMs = round3(stopWatch.lastTaskInfo().getTimeNanos() / 1_000_000.0);
            runsMs.add(durationMs);
        }

        double minMs = runsMs.stream().mapToDouble(Double::doubleValue).min().orElse(0.0);
        double maxMs = runsMs.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
        double totalMs = round3(stopWatch.getTotalTimeNanos() / 1_000_000.0);
        double avgMs = round3(runsMs.stream().mapToDouble(Double::doubleValue).average().orElse(0.0));

        List<String> explainPlan = null;
        Double dbPlanningMs = null;
        Double dbExecutionMs = null;

        if (includeExplain) {
            explainPlan = jdbcTemplate.query(
                    "EXPLAIN (ANALYZE, BUFFERS) " + sql,
                    (rs, rowNum) -> rs.getString(1),
                    args
            );
            dbPlanningMs = extractMetric(explainPlan, PLANNING_TIME_PATTERN);
            dbExecutionMs = extractMetric(explainPlan, EXECUTION_TIME_PATTERN);
        }

        return BenchmarkPhaseResultDto.builder()
                .indexed(indexed)
                .rowsMatched(rowsMatched)
                .minTimeMs(minMs)
                .maxTimeMs(maxMs)
                .avgTimeMs(avgMs)
                .totalTimeMs(totalMs)
                .runsMs(runsMs)
                .dbPlanningTimeMs(dbPlanningMs)
                .dbExecutionTimeMs(dbExecutionMs)
                .explainPlan(explainPlan)
                .build();
    }

    private long runQuery(String sql, boolean isScalarCountQuery, Object... args) {
        if (isScalarCountQuery) {
            Long count = jdbcTemplate.queryForObject(sql, Long.class, args);
            return count != null ? count : 0L;
        }
        Long count = jdbcTemplate.query(sql, (ResultSetExtractor<Long>) rs -> {
            long rows = 0;
            while (rs.next()) {
                rows++;
            }
            return rows;
        }, args);
        return count != null ? count : 0L;
    }

    private String formatTsQuery(String rawQuery) {
        String trimmed = rawQuery.trim();
        if (trimmed.contains("&") || trimmed.contains("|") || trimmed.contains("!")) {
            return trimmed;
        }
        return trimmed.replaceAll("\\s+", " & ");
    }

    private Double extractMetric(List<String> planLines, Pattern pattern) {
        if (planLines == null) return null;
        for (String line : planLines) {
            Matcher matcher = pattern.matcher(line);
            if (matcher.find()) {
                return Double.parseDouble(matcher.group(1));
            }
        }
        return null;
    }

    private Double calculateSpeedup(Double withoutIndexMs, Double withIndexMs) {
        if (withoutIndexMs == null || withIndexMs == null || withIndexMs <= 0.0) {
            return null;
        }
        return Math.round((withoutIndexMs / withIndexMs) * 100.0) / 100.0;
    }

    private double round3(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }
}