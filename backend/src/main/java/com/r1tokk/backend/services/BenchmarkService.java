package com.r1tokk.backend.services;

import com.r1tokk.backend.dto.BenchmarkMode;
import com.r1tokk.backend.dto.BenchmarkOperationResultDto;
import com.r1tokk.backend.dto.BenchmarkPhaseResultDto;
import com.r1tokk.backend.dto.BenchmarkResultDto;
import com.r1tokk.backend.dto.BenchmarkScenario;
import com.r1tokk.backend.dto.BenchmarkScenarioDto;
import com.r1tokk.backend.dto.IndexInfoDto;
import com.r1tokk.backend.dto.ManagedIndex;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
import java.util.UUID;
import java.util.concurrent.locks.ReentrantLock;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Service
@RequiredArgsConstructor
public class BenchmarkService {

    private static final int DEFAULT_WRITE_ROWS = 500;
    private static final int MAX_ITERATIONS = 50;
    private static final int MAX_WRITE_ROWS = 5000;

    private final JdbcTemplate jdbcTemplate;
    private final IndexManagementService indexManagementService;
    private final PlatformTransactionManager transactionManager;

    private final ReentrantLock benchmarkLock = new ReentrantLock();

    private static final Pattern PLANNING_TIME_PATTERN = Pattern.compile("Planning Time:\\s+([0-9.]+)\\s+ms");
    private static final Pattern EXECUTION_TIME_PATTERN = Pattern.compile("Execution Time:\\s+([0-9.]+)\\s+ms");

    private record ReadSpec(boolean scalarCountQuery, Object[] args) {}
    private record WriteSpec(Object[] args) {}
    private record SequenceSnapshot(String sequenceName, long lastValue, boolean isCalled) {}

    public List<BenchmarkScenarioDto> getAvailableScenarios() {
        return Arrays.stream(BenchmarkScenario.values())
                .map(s -> BenchmarkScenarioDto.builder()
                        .scenario(s.name())
                        .description(s.getDescription())
                        .writeDescription(s.getWriteDescription())
                        .tableName(s.getTableName())
                        .sqlTemplate(s.getSqlTemplate())
                        .readSqlTemplate(s.getReadSqlTemplate())
                        .writeSqlTemplate(s.getWriteSqlTemplate())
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
        return runScenario(
                scenario,
                iterations,
                DEFAULT_WRITE_ROWS,
                BenchmarkMode.BOTH,
                includeExplain,
                documentId,
                searchTerm,
                ftsQuery,
                jsonFilter,
                start,
                end
        );
    }

    public BenchmarkResultDto runScenario(
            BenchmarkScenario scenario,
            int iterations,
            int writeRows,
            BenchmarkMode mode,
            boolean includeExplain,
            Integer documentId,
            String searchTerm,
            String ftsQuery,
            String jsonFilter,
            LocalDateTime start,
            LocalDateTime end
    ) {
        int safeIterations = Math.max(1, Math.min(iterations, MAX_ITERATIONS));
        int safeWriteRows = Math.max(1, Math.min(writeRows, MAX_WRITE_ROWS));
        BenchmarkMode effectiveMode = mode != null ? mode : BenchmarkMode.BOTH;

        ManagedIndex managedIndex = scenario.getManagedIndex();

        benchmarkLock.lock();
        try {
            indexManagementService.ensureIndexExists(managedIndex);
            IndexInfoDto indexInfo = indexManagementService.getIndexStatus(managedIndex);

            BenchmarkOperationResultDto readResult = null;
            if (effectiveMode.includesRead()) {
                ReadSpec readSpec = buildReadSpec(
                        scenario, documentId, searchTerm, ftsQuery, jsonFilter, start, end
                );
                readResult = executeReadComparison(scenario, safeIterations, includeExplain, readSpec);
            }

            BenchmarkOperationResultDto writeResult = null;
            if (effectiveMode.includesWrite()) {
                WriteSpec writeSpec = buildWriteSpec(
                        scenario, safeWriteRows, documentId, searchTerm
                );
                writeResult = executeWriteComparison(scenario, safeIterations, safeWriteRows, includeExplain, writeSpec);
            }

            boolean restored = indexManagementService.indexExists(managedIndex.getIndexName());

            return BenchmarkResultDto.builder()
                    .scenario(scenario)
                    .description(scenario.getDescription())
                    .writeDescription(scenario.getWriteDescription())
                    .tableName(scenario.getTableName())
                    .mode(effectiveMode)
                    .sql(scenario.getReadSqlTemplate())
                    .readSql(scenario.getReadSqlTemplate())
                    .writeSql(scenario.getWriteSqlTemplate())
                    .iterations(safeIterations)
                    .writeRows(safeWriteRows)
                    .indexName(managedIndex.getIndexName())
                    .indexType(managedIndex.getIndexType())
                    .indexSizeBytes(indexInfo.getIndexSizeBytes())
                    .indexSizePretty(indexInfo.getIndexSizePretty())
                    .tableSizePretty(indexInfo.getTableSizePretty())
                    .readTest(readResult)
                    .writeTest(writeResult)
                    .withIndex(readResult != null ? readResult.getWithIndex() : null)
                    .withoutIndex(readResult != null ? readResult.getWithoutIndex() : null)
                    .avgSpeedupFactor(readResult != null ? readResult.getAvgSpeedupFactor() : null)
                    .dbSpeedupFactor(readResult != null ? readResult.getDbSpeedupFactor() : null)
                    .writeWithIndex(writeResult != null ? writeResult.getWithIndex() : null)
                    .writeWithoutIndex(writeResult != null ? writeResult.getWithoutIndex() : null)
                    .writeAvgSlowdownFactor(writeResult != null ? writeResult.getAvgSlowdownFactor() : null)
                    .writeDbSlowdownFactor(writeResult != null ? writeResult.getDbSlowdownFactor() : null)
                    .writeAvgOverheadPercent(writeResult != null ? writeResult.getAvgOverheadPercent() : null)
                    .writeDbOverheadPercent(writeResult != null ? writeResult.getDbOverheadPercent() : null)
                    .restoredToDefaultState(restored)
                    .executedAt(LocalDateTime.now())
                    .build();
        } finally {
            benchmarkLock.unlock();
        }
    }

    public List<BenchmarkResultDto> runAllScenarios(int iterations, boolean includeExplain) {
        return runAllScenarios(iterations, DEFAULT_WRITE_ROWS, BenchmarkMode.BOTH, includeExplain);
    }

    public List<BenchmarkResultDto> runAllScenarios(
            int iterations,
            int writeRows,
            BenchmarkMode mode,
            boolean includeExplain
    ) {
        List<BenchmarkResultDto> results = new ArrayList<>();
        for (BenchmarkScenario scenario : BenchmarkScenario.values()) {
            results.add(runScenario(
                    scenario, iterations, writeRows, mode, includeExplain,
                    null, null, null, null, null, null
            ));
        }
        return results;
    }

    private ReadSpec buildReadSpec(
            BenchmarkScenario scenario,
            Integer documentId,
            String searchTerm,
            String ftsQuery,
            String jsonFilter,
            LocalDateTime start,
            LocalDateTime end
    ) {
        return switch (scenario) {
            case COMPOSITE_BTREE -> {
                int targetDocId = documentId != null ? documentId : 100;
                yield new ReadSpec(false, new Object[]{targetDocId});
            }
            case HASH_EXACT_MATCH -> {
                String term = (searchTerm != null && !searchTerm.isBlank()) ? searchTerm.trim() : "PostgreSQL";
                yield new ReadSpec(true, new Object[]{term});
            }
            case GIN_FTS -> {
                String rawQuery = (ftsQuery != null && !ftsQuery.isBlank()) ? ftsQuery : "курсова & бази";
                String formatted = formatTsQuery(rawQuery);
                yield new ReadSpec(false, new Object[]{formatted});
            }
            case LIKE_FTS_BASELINE -> {
                String raw = (ftsQuery != null && !ftsQuery.isBlank()) ? ftsQuery : "курсова";
                String pattern = raw.contains("%") ? raw : "%" + raw + "%";
                yield new ReadSpec(false, new Object[]{pattern});
            }
            case GIN_JSONB -> {
                String json = (jsonFilter != null && !jsonFilter.isBlank())
                        ? jsonFilter
                        : "{\"status\": \"published\"}";
                yield new ReadSpec(false, new Object[]{json});
            }
            case BRIN_TIME_RANGE -> {
                LocalDateTime from = start != null ? start : LocalDateTime.of(2026, 1, 1, 0, 0, 0);
                LocalDateTime to = end != null ? end : LocalDateTime.of(2026, 1, 7, 0, 0, 0);
                yield new ReadSpec(false, new Object[]{Timestamp.valueOf(from), Timestamp.valueOf(to)});
            }
            case PARTIAL_PDF -> {
                int pdfDocId = documentId != null ? documentId : 21;
                yield new ReadSpec(false, new Object[]{pdfDocId});
            }
        };
    }

    private WriteSpec buildWriteSpec(
            BenchmarkScenario scenario,
            int writeRows,
            Integer documentId,
            String searchTerm
    ) {
        return switch (scenario) {
            case COMPOSITE_BTREE, GIN_FTS -> {
                Integer validDocId = resolveDocumentId(documentId);
                String validBlockType = resolveBlockType();
                yield new WriteSpec(new Object[]{validDocId, validBlockType, writeRows});
            }
            case HASH_EXACT_MATCH -> {
                UUID validUserId = resolveUserId();
                String rawTerm = (searchTerm != null && !searchTerm.isBlank()) ? searchTerm.trim() : "PostgreSQL";
                String safeTerm = rawTerm.length() > 200 ? rawTerm.substring(0, 200) : rawTerm;
                yield new WriteSpec(new Object[]{validUserId, safeTerm, writeRows});
            }
            case LIKE_FTS_BASELINE -> new WriteSpec(new Object[]{writeRows});
            case GIN_JSONB -> {
                Integer validCategoryId = resolveCategoryId();
                UUID validAuthorId = resolveUserId();
                yield new WriteSpec(new Object[]{validCategoryId, validAuthorId, writeRows});
            }
            case BRIN_TIME_RANGE -> {
                Integer validDocId = resolveDocumentId(null);
                UUID validUserId = resolveUserId();
                String validAction = resolveAuditAction();
                yield new WriteSpec(new Object[]{validDocId, validUserId, validAction, writeRows});
            }
            case PARTIAL_PDF -> {
                Integer validDocId = resolveDocumentId(documentId);
                yield new WriteSpec(new Object[]{validDocId, writeRows});
            }
        };
    }

    private BenchmarkOperationResultDto executeReadComparison(
            BenchmarkScenario scenario,
            int iterations,
            boolean includeExplain,
            ReadSpec readSpec
    ) {
        ManagedIndex managedIndex = scenario.getManagedIndex();

        TransactionTemplate readOnlyTx = new TransactionTemplate(transactionManager);
        readOnlyTx.setReadOnly(true);
        readOnlyTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        BenchmarkPhaseResultDto withIndexResult = readOnlyTx.execute(status ->
                runTimedReadPhase(
                        scenario, true, iterations, includeExplain,
                        readSpec.scalarCountQuery(), readSpec.args()
                )
        );

        TransactionTemplate rollbackTx = new TransactionTemplate(transactionManager);
        rollbackTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

        BenchmarkPhaseResultDto withoutIndexResult = rollbackTx.execute(status -> {
            try {
                jdbcTemplate.execute("DROP INDEX IF EXISTS " + managedIndex.getIndexName());
                return runTimedReadPhase(
                        scenario, false, iterations, includeExplain,
                        readSpec.scalarCountQuery(), readSpec.args()
                );
            } finally {
                status.setRollbackOnly();
            }
        });

        return buildOperationResult(
                "READ",
                scenario.getDescription(),
                scenario.getReadSqlTemplate(),
                iterations,
                null,
                withoutIndexResult,
                withIndexResult
        );
    }

    private BenchmarkOperationResultDto executeWriteComparison(
            BenchmarkScenario scenario,
            int iterations,
            int writeRows,
            boolean includeExplain,
            WriteSpec writeSpec
    ) {
        ManagedIndex managedIndex = scenario.getManagedIndex();
        SequenceSnapshot seqSnapshot = captureSequenceSnapshot(
                scenario.getTableName(), scenario.getPrimaryKeyColumn()
        );

        try {
            TransactionTemplate rollbackTx = new TransactionTemplate(transactionManager);
            rollbackTx.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);

            BenchmarkPhaseResultDto withIndexResult = rollbackTx.execute(status -> {
                try {
                    return runTimedWritePhase(scenario, true, iterations, includeExplain, writeSpec.args());
                } finally {
                    status.setRollbackOnly();
                }
            });

            BenchmarkPhaseResultDto withoutIndexResult = rollbackTx.execute(status -> {
                try {
                    jdbcTemplate.execute("DROP INDEX IF EXISTS " + managedIndex.getIndexName());
                    return runTimedWritePhase(scenario, false, iterations, includeExplain, writeSpec.args());
                } finally {
                    status.setRollbackOnly();
                }
            });

            return buildOperationResult(
                    "WRITE",
                    scenario.getWriteDescription(),
                    scenario.getWriteSqlTemplate(),
                    iterations,
                    writeRows,
                    withoutIndexResult,
                    withIndexResult
            );
        } finally {
            restoreSequenceSnapshot(seqSnapshot);
        }
    }

    private BenchmarkOperationResultDto buildOperationResult(
            String operationType,
            String description,
            String sql,
            int iterations,
            Integer writeRows,
            BenchmarkPhaseResultDto withoutIndexResult,
            BenchmarkPhaseResultDto withIndexResult
    ) {
        Double withoutAvg = withoutIndexResult != null ? withoutIndexResult.getAvgTimeMs() : null;
        Double withAvg = withIndexResult != null ? withIndexResult.getAvgTimeMs() : null;
        Double withoutDb = withoutIndexResult != null ? withoutIndexResult.getDbExecutionTimeMs() : null;
        Double withDb = withIndexResult != null ? withIndexResult.getDbExecutionTimeMs() : null;

        return BenchmarkOperationResultDto.builder()
                .operationType(operationType)
                .description(description)
                .sql(sql)
                .iterations(iterations)
                .writeRows(writeRows)
                .withoutIndex(withoutIndexResult)
                .withIndex(withIndexResult)
                .avgSpeedupFactor(calculateRatio(withoutAvg, withAvg))
                .dbSpeedupFactor(calculateRatio(withoutDb, withDb))
                .avgSlowdownFactor(calculateRatio(withAvg, withoutAvg))
                .dbSlowdownFactor(calculateRatio(withDb, withoutDb))
                .avgOverheadPercent(calculateOverheadPercent(withoutAvg, withAvg))
                .dbOverheadPercent(calculateOverheadPercent(withoutDb, withDb))
                .build();
    }

    private BenchmarkPhaseResultDto runTimedReadPhase(
            BenchmarkScenario scenario,
            boolean indexed,
            int iterations,
            boolean includeExplain,
            boolean isScalarCountQuery,
            Object... args
    ) {
        String sql = scenario.getReadSqlTemplate();
        StopWatch stopWatch = new StopWatch(scenario.name() + "-read" + (indexed ? "-indexed" : "-unindexed"));
        List<Double> runsMs = new ArrayList<>(iterations);
        long rowsMatched = 0;

        for (int i = 1; i <= iterations; i++) {
            stopWatch.start("read-run-" + i);
            rowsMatched = runSelectQuery(sql, isScalarCountQuery, args);
            stopWatch.stop();

            double durationMs = round3(stopWatch.lastTaskInfo().getTimeNanos() / 1_000_000.0);
            runsMs.add(durationMs);
        }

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

        return buildPhaseResult(indexed, rowsMatched, runsMs, stopWatch.getTotalTimeNanos(),
                dbPlanningMs, dbExecutionMs, explainPlan);
    }

    private BenchmarkPhaseResultDto runTimedWritePhase(
            BenchmarkScenario scenario,
            boolean indexed,
            int iterations,
            boolean includeExplain,
            Object... args
    ) {
        String sql = scenario.getWriteSqlTemplate();
        StopWatch stopWatch = new StopWatch(scenario.name() + "-write" + (indexed ? "-indexed" : "-unindexed"));
        List<Double> runsMs = new ArrayList<>(iterations);
        long rowsAffected = 0;

        for (int i = 1; i <= iterations; i++) {
            jdbcTemplate.execute("SAVEPOINT bench_write_sp");
            try {
                stopWatch.start("write-run-" + i);
                rowsAffected = jdbcTemplate.update(sql, args);
                stopWatch.stop();
            } finally {
                jdbcTemplate.execute("ROLLBACK TO SAVEPOINT bench_write_sp");
                jdbcTemplate.execute("RELEASE SAVEPOINT bench_write_sp");
            }

            double durationMs = round3(stopWatch.lastTaskInfo().getTimeNanos() / 1_000_000.0);
            runsMs.add(durationMs);
        }

        List<String> explainPlan = null;
        Double dbPlanningMs = null;
        Double dbExecutionMs = null;

        if (includeExplain) {
            jdbcTemplate.execute("SAVEPOINT bench_explain_sp");
            try {
                explainPlan = jdbcTemplate.query(
                        "EXPLAIN (ANALYZE, BUFFERS) " + sql,
                        (rs, rowNum) -> rs.getString(1),
                        args
                );
            } finally {
                jdbcTemplate.execute("ROLLBACK TO SAVEPOINT bench_explain_sp");
                jdbcTemplate.execute("RELEASE SAVEPOINT bench_explain_sp");
            }
            dbPlanningMs = extractMetric(explainPlan, PLANNING_TIME_PATTERN);
            dbExecutionMs = extractMetric(explainPlan, EXECUTION_TIME_PATTERN);
        }

        return buildPhaseResult(indexed, rowsAffected, runsMs, stopWatch.getTotalTimeNanos(),
                dbPlanningMs, dbExecutionMs, explainPlan);
    }

    private BenchmarkPhaseResultDto buildPhaseResult(
            boolean indexed,
            long rowsMatched,
            List<Double> runsMs,
            long totalTimeNanos,
            Double dbPlanningMs,
            Double dbExecutionMs,
            List<String> explainPlan
    ) {
        double minMs = runsMs.stream().mapToDouble(Double::doubleValue).min().orElse(0.0);
        double maxMs = runsMs.stream().mapToDouble(Double::doubleValue).max().orElse(0.0);
        double totalMs = round3(totalTimeNanos / 1_000_000.0);
        double avgMs = round3(runsMs.stream().mapToDouble(Double::doubleValue).average().orElse(0.0));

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

    private long runSelectQuery(String sql, boolean isScalarCountQuery, Object... args) {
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

    private Integer resolveDocumentId(Integer preferredDocumentId) {
        if (preferredDocumentId != null) {
            Boolean exists = querySingleOrNull(
                    "SELECT EXISTS (SELECT 1 FROM documents WHERE document_id = ?)",
                    Boolean.class,
                    preferredDocumentId
            );
            if (Boolean.TRUE.equals(exists)) {
                return preferredDocumentId;
            }
        }
        return querySingleOrNull(
                "SELECT document_id FROM documents ORDER BY document_id LIMIT 1",
                Integer.class
        );
    }

    private Integer resolveCategoryId() {
        return querySingleOrNull(
                "SELECT category_id FROM categories ORDER BY category_id LIMIT 1",
                Integer.class
        );
    }

    private UUID resolveUserId() {
        return querySingleOrNull(
                "SELECT user_id FROM users LIMIT 1",
                UUID.class
        );
    }

    private String resolveBlockType() {
        String blockType = querySingleOrNull(
                "SELECT block_type FROM blocks LIMIT 1",
                String.class
        );
        return (blockType != null && !blockType.isBlank()) ? blockType : "TEXT";
    }

    private String resolveAuditAction() {
        String action = querySingleOrNull(
                "SELECT action FROM audit_logs LIMIT 1",
                String.class
        );
        return (action != null && !action.isBlank()) ? action : "VIEW";
    }

    private <T> T querySingleOrNull(String sql, Class<T> requiredType, Object... args) {
        List<T> rows = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> rs.getObject(1, requiredType),
                args
        );
        return (rows == null || rows.isEmpty()) ? null : rows.get(0);
    }

    private SequenceSnapshot captureSequenceSnapshot(String tableName, String pkColumn) {
        if (pkColumn == null || pkColumn.isBlank()) {
            return null;
        }
        try {
            String seqName = querySingleOrNull(
                    "SELECT pg_get_serial_sequence(?, ?)",
                    String.class,
                    tableName,
                    pkColumn
            );
            if (seqName == null || seqName.isBlank()) {
                return null;
            }
            List<SequenceSnapshot> snapshots = jdbcTemplate.query(
                    "SELECT last_value, is_called FROM " + seqName,
                    (rs, rowNum) -> new SequenceSnapshot(seqName, rs.getLong(1), rs.getBoolean(2))
            );
            return (snapshots == null || snapshots.isEmpty()) ? null : snapshots.get(0);
        } catch (Exception ex) {
            log.debug("Skipping sequence snapshot for {}.{}: {}", tableName, pkColumn, ex.getMessage());
            return null;
        }
    }

    private void restoreSequenceSnapshot(SequenceSnapshot snapshot) {
        if (snapshot == null) {
            return;
        }
        try {
            jdbcTemplate.queryForObject(
                    "SELECT setval(?, ?, ?)",
                    Long.class,
                    snapshot.sequenceName(),
                    snapshot.lastValue(),
                    snapshot.isCalled()
            );
        } catch (Exception ex) {
            log.debug("Failed to restore sequence {}: {}", snapshot.sequenceName(), ex.getMessage());
        }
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

    private Double calculateRatio(Double numeratorMs, Double denominatorMs) {
        if (numeratorMs == null || denominatorMs == null || denominatorMs <= 0.0) {
            return null;
        }
        return Math.round((numeratorMs / denominatorMs) * 100.0) / 100.0;
    }

    private Double calculateOverheadPercent(Double withoutIndexMs, Double withIndexMs) {
        if (withoutIndexMs == null || withIndexMs == null || withoutIndexMs <= 0.0) {
            return null;
        }
        return Math.round(((withIndexMs - withoutIndexMs) / withoutIndexMs) * 10000.0) / 100.0;
    }

    private double round3(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }
}
