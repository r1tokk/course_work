package com.r1tokk.backend.services;

import com.r1tokk.backend.dto.BenchmarkResultDto;
import com.r1tokk.backend.dto.BenchmarkScenario;
import com.r1tokk.backend.dto.BenchmarkScenarioDto;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StopWatch;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class BenchmarkService {

    private final JdbcTemplate jdbcTemplate;

    private static final Pattern PLANNING_TIME_PATTERN = Pattern.compile("Planning Time:\\s+([0-9.]+)\\s+ms");
    private static final Pattern EXECUTION_TIME_PATTERN = Pattern.compile("Execution Time:\\s+([0-9.]+)\\s+ms");

    public List<BenchmarkScenarioDto> getAvailableScenarios() {
        return Arrays.stream(BenchmarkScenario.values())
                .map(s -> BenchmarkScenarioDto.builder()
                        .scenario(s.name())
                        .description(s.getDescription())
                        .tableName(s.getTableName())
                        .sqlTemplate(s.getSqlTemplate())
                        .build())
                .toList();
    }

    @Transactional(readOnly = true)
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
                yield executeBenchmark(scenario, safeIterations, includeExplain, false, targetDocId);
            }
            case HASH_EXACT_MATCH -> {
                String term = (searchTerm != null && !searchTerm.isBlank()) ? searchTerm : "PostgreSQL";
                yield executeBenchmark(scenario, safeIterations, includeExplain, true, term);
            }
            case GIN_FTS -> {
                String rawQuery = (ftsQuery != null && !ftsQuery.isBlank()) ? ftsQuery : "курсова & бази";
                String formatted = formatTsQuery(rawQuery);
                yield executeBenchmark(scenario, safeIterations, includeExplain, false, formatted);
            }
            case LIKE_FTS_BASELINE -> {
                String raw = (ftsQuery != null && !ftsQuery.isBlank()) ? ftsQuery : "курсова";
                String pattern = raw.contains("%") ? raw : "%" + raw + "%";
                yield executeBenchmark(scenario, safeIterations, includeExplain, false, pattern);
            }
            case GIN_JSONB -> {
                String json = (jsonFilter != null && !jsonFilter.isBlank())
                        ? jsonFilter
                        : "{\"status\": \"published\"}";
                yield executeBenchmark(scenario, safeIterations, includeExplain, false, json);
            }
            case BRIN_TIME_RANGE -> {
                LocalDateTime from = start != null ? start : LocalDateTime.of(2026, 1, 1, 0, 0, 0);
                LocalDateTime to = end != null ? end : LocalDateTime.of(2026, 1, 7, 0, 0, 0);
                yield executeBenchmark(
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
                yield executeBenchmark(scenario, safeIterations, includeExplain, false, pdfDocId);
            }
        };
    }

    @Transactional(readOnly = true)
    public List<BenchmarkResultDto> runAllScenarios(int iterations, boolean includeExplain) {
        List<BenchmarkResultDto> results = new ArrayList<>();
        for (BenchmarkScenario scenario : BenchmarkScenario.values()) {
            results.add(runScenario(scenario, iterations, includeExplain, null, null, null, null, null, null));
        }
        return results;
    }

    private BenchmarkResultDto executeBenchmark(
            BenchmarkScenario scenario,
            int iterations,
            boolean includeExplain,
            boolean isScalarCountQuery,
            Object... args
    ) {
        String sql = scenario.getSqlTemplate();
        StopWatch stopWatch = new StopWatch(scenario.name());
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

        return BenchmarkResultDto.builder()
                .scenario(scenario)
                .description(scenario.getDescription())
                .tableName(scenario.getTableName())
                .sql(sql)
                .iterations(iterations)
                .rowsMatched(rowsMatched)
                .minTimeMs(minMs)
                .maxTimeMs(maxMs)
                .avgTimeMs(avgMs)
                .totalTimeMs(totalMs)
                .runsMs(runsMs)
                .dbPlanningTimeMs(dbPlanningMs)
                .dbExecutionTimeMs(dbExecutionMs)
                .explainPlan(explainPlan)
                .executedAt(LocalDateTime.now())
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

    private double round3(double value) {
        return Math.round(value * 1000.0) / 1000.0;
    }
}