package com.r1tokk.backend.services;

import com.r1tokk.backend.dto.BenchmarkMode;
import com.r1tokk.backend.dto.BenchmarkResultDto;
import com.r1tokk.backend.dto.BenchmarkScenario;
import com.r1tokk.backend.dto.BenchmarkScenarioDto;
import com.r1tokk.backend.dto.IndexInfoDto;
import com.r1tokk.backend.dto.ManagedIndex;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("unchecked")
class BenchmarkServiceTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @Mock
    private IndexManagementService indexManagementService;

    @Mock
    private PlatformTransactionManager transactionManager;

    private BenchmarkService benchmarkService;

    private List<SimpleTransactionStatus> createdStatuses;

    @BeforeEach
    void setUp() {
        createdStatuses = new ArrayList<>();
        lenient().when(transactionManager.getTransaction(any()))
                .thenAnswer(inv -> {
                    SimpleTransactionStatus status = new SimpleTransactionStatus();
                    createdStatuses.add(status);
                    return status;
                });
        lenient().when(indexManagementService.getIndexStatus(any(ManagedIndex.class)))
                .thenAnswer(inv -> {
                    ManagedIndex idx = inv.getArgument(0);
                    return IndexInfoDto.builder()
                            .id(idx.name())
                            .indexName(idx.getIndexName())
                            .tableName(idx.getTableName())
                            .indexType(idx.getIndexType())
                            .exists(true)
                            .indexSizeBytes(81920L)
                            .indexSizePretty("80 kB")
                            .tableSizePretty("12 MB")
                            .build();
                });
        lenient().when(indexManagementService.indexExists(anyString())).thenReturn(true);

        benchmarkService = new BenchmarkService(jdbcTemplate, indexManagementService, transactionManager);
    }

    @Test
    void getAvailableScenariosIncludesReadAndWriteTemplates() {
        List<BenchmarkScenarioDto> scenarios = benchmarkService.getAvailableScenarios();

        assertEquals(BenchmarkScenario.values().length, scenarios.size());
        for (BenchmarkScenarioDto dto : scenarios) {
            assertNotNull(dto.getScenario());
            assertNotNull(dto.getDescription());
            assertNotNull(dto.getWriteDescription());
            assertNotNull(dto.getReadSqlTemplate());
            assertNotNull(dto.getWriteSqlTemplate());
            assertTrue(
                    dto.getWriteSqlTemplate().startsWith("INSERT ") ||
                            dto.getWriteSqlTemplate().startsWith("UPDATE "),
                    "Write SQL must be INSERT or UPDATE for " + dto.getScenario()
            );
        }
    }

    @Test
    void runScenarioBothModeExecutesReadAndWriteWithSavepointsAndRollbacks() {
        List<String> executedDdlAndSavepoints = new ArrayList<>();
        doAnswer(inv -> {
            executedDdlAndSavepoints.add(inv.getArgument(0, String.class));
            return null;
        }).when(jdbcTemplate).execute(anyString());

        when(jdbcTemplate.query(anyString(), any(ResultSetExtractor.class), any(Object[].class)))
                .thenReturn(42L);
        when(jdbcTemplate.update(anyString(), any(Object[].class)))
                .thenReturn(250);

        when(jdbcTemplate.query(anyString(), any(RowMapper.class), any(Object[].class)))
                .thenAnswer(inv -> {
                    String sql = inv.getArgument(0, String.class);
                    if (sql.startsWith("EXPLAIN (ANALYZE, BUFFERS) SELECT")) {
                        boolean dropped = executedDdlAndSavepoints.stream()
                                .filter(s -> s.startsWith("DROP INDEX"))
                                .count() == 1;
                        return List.of(
                                dropped ? "Seq Scan on blocks" : "Index Scan using idx_blocks_doc_sort",
                                "Planning Time: 0.120 ms",
                                dropped ? "Execution Time: 12.000 ms" : "Execution Time: 1.500 ms"
                        );
                    }
                    if (sql.startsWith("EXPLAIN (ANALYZE, BUFFERS) INSERT")) {
                        boolean dropped = executedDdlAndSavepoints.stream()
                                .filter(s -> s.startsWith("DROP INDEX"))
                                .count() == 2;
                        return List.of(
                                "Insert on blocks",
                                "Planning Time: 0.150 ms",
                                dropped ? "Execution Time: 4.000 ms" : "Execution Time: 6.000 ms"
                        );
                    }
                    return List.of();
                });

        BenchmarkResultDto result = benchmarkService.runScenario(
                BenchmarkScenario.COMPOSITE_BTREE,
                3,
                250,
                BenchmarkMode.BOTH,
                true,
                100,
                null,
                null,
                null,
                null,
                null
        );

        assertEquals(BenchmarkScenario.COMPOSITE_BTREE, result.getScenario());
        assertEquals(BenchmarkMode.BOTH, result.getMode());
        assertEquals(3, result.getIterations());
        assertEquals(250, result.getWriteRows());
        assertTrue(result.isRestoredToDefaultState());

        // Read test assertions
        assertNotNull(result.getReadTest());
        assertEquals("READ", result.getReadTest().getOperationType());
        assertEquals(42L, result.getReadTest().getWithIndex().getRowsMatched());
        assertEquals(42L, result.getReadTest().getWithoutIndex().getRowsMatched());
        assertEquals(8.0, result.getReadTest().getDbSpeedupFactor());
        assertEquals(8.0, result.getDbSpeedupFactor());

        // Write test assertions (6.0ms with index vs 4.0ms without index => 1.5x slowdown, +50% overhead)
        assertNotNull(result.getWriteTest());
        assertEquals("WRITE", result.getWriteTest().getOperationType());
        assertEquals(250, result.getWriteTest().getWriteRows());
        assertEquals(250L, result.getWriteTest().getWithIndex().getRowsMatched());
        assertEquals(250L, result.getWriteTest().getWithoutIndex().getRowsMatched());
        assertEquals(1.5, result.getWriteTest().getDbSlowdownFactor());
        assertEquals(50.0, result.getWriteTest().getDbOverheadPercent());
        assertEquals(1.5, result.getWriteDbSlowdownFactor());
        assertEquals(50.0, result.getWriteDbOverheadPercent());

        // Verify savepoints were used for every write iteration (3 * 2 phases) + 2 write explains = 8 savepoints
        long savepointCount = executedDdlAndSavepoints.stream()
                .filter(s -> s.startsWith("SAVEPOINT "))
                .count();
        long rollbackSavepointCount = executedDdlAndSavepoints.stream()
                .filter(s -> s.startsWith("ROLLBACK TO SAVEPOINT "))
                .count();
        assertEquals(8, savepointCount);
        assertEquals(8, rollbackSavepointCount);

        // Verify 4 transactions were opened: read indexed (commit), read unindexed (rollbackOnly),
        // write indexed (rollbackOnly), write unindexed (rollbackOnly)
        assertEquals(4, createdStatuses.size());
        assertFalse(createdStatuses.get(0).isRollbackOnly());
        assertTrue(createdStatuses.get(1).isRollbackOnly());
        assertTrue(createdStatuses.get(2).isRollbackOnly());
        assertTrue(createdStatuses.get(3).isRollbackOnly());
        verify(transactionManager, times(4)).commit(any(TransactionStatus.class));
    }

    @Test
    void runScenarioReadOnlyAndWriteOnlyModesRespectSelectedMode() {
        when(jdbcTemplate.queryForObject(startsWith("SELECT COUNT(*)"), eq(Long.class), any(Object[].class)))
                .thenReturn(15L);
        when(jdbcTemplate.update(anyString(), any(Object[].class))).thenReturn(100);
        lenient().when(jdbcTemplate.query(anyString(), any(RowMapper.class), any(Object[].class)))
                .thenReturn(List.of());

        BenchmarkResultDto readOnly = benchmarkService.runScenario(
                BenchmarkScenario.HASH_EXACT_MATCH,
                2,
                100,
                BenchmarkMode.READ,
                false,
                null,
                "PostgreSQL",
                null,
                null,
                null,
                null
        );
        assertNotNull(readOnly.getReadTest());
        assertNull(readOnly.getWriteTest());
        assertNotNull(readOnly.getWithIndex());
        assertNull(readOnly.getWriteWithIndex());

        BenchmarkResultDto writeOnly = benchmarkService.runScenario(
                BenchmarkScenario.HASH_EXACT_MATCH,
                2,
                100,
                BenchmarkMode.WRITE,
                false,
                null,
                "PostgreSQL",
                null,
                null,
                null,
                null
        );
        assertNull(writeOnly.getReadTest());
        assertNotNull(writeOnly.getWriteTest());
        assertNull(writeOnly.getWithIndex());
        assertNotNull(writeOnly.getWriteWithIndex());
    }

    @Test
    void runAllScenariosExecutesEveryScenarioInBothMode() {
        lenient().when(jdbcTemplate.query(anyString(), any(ResultSetExtractor.class), any(Object[].class)))
                .thenReturn(10L);
        lenient().when(jdbcTemplate.queryForObject(startsWith("SELECT COUNT(*)"), eq(Long.class), any(Object[].class)))
                .thenReturn(10L);
        lenient().when(jdbcTemplate.update(anyString(), any(Object[].class)))
                .thenReturn(50);
        lenient().when(jdbcTemplate.query(anyString(), any(RowMapper.class), any(Object[].class)))
                .thenReturn(List.of());

        List<BenchmarkResultDto> results = benchmarkService.runAllScenarios(1, 50, BenchmarkMode.BOTH, false);

        assertEquals(BenchmarkScenario.values().length, results.size());
        for (BenchmarkResultDto res : results) {
            assertNotNull(res.getReadTest(), "Missing readTest for " + res.getScenario());
            assertNotNull(res.getWriteTest(), "Missing writeTest for " + res.getScenario());
        }
    }

    @Test
    void writePhaseSnapshotsAndRestoresSequenceAndClampsBounds() {
        lenient().when(jdbcTemplate.query(anyString(), any(RowMapper.class), any(Object[].class)))
                .thenReturn(List.of());
        when(jdbcTemplate.query(eq("SELECT pg_get_serial_sequence(?, ?)"), any(RowMapper.class), any(Object[].class)))
                .thenReturn(List.of("public.blocks_block_id_seq"));
        when(jdbcTemplate.query(eq("SELECT last_value, is_called FROM public.blocks_block_id_seq"), any(RowMapper.class)))
                .thenAnswer(inv -> {
                    RowMapper<?> mapper = inv.getArgument(1);
                    var rs = mock(java.sql.ResultSet.class);
                    when(rs.getLong(1)).thenReturn(1500L);
                    when(rs.getBoolean(2)).thenReturn(true);
                    return List.of(mapper.mapRow(rs, 0));
                });
        when(jdbcTemplate.update(anyString(), any(Object[].class))).thenReturn(5000);
        when(jdbcTemplate.queryForObject(
                eq("SELECT setval(?, ?, ?)"),
                eq(Long.class),
                eq("public.blocks_block_id_seq"),
                eq(1500L),
                eq(true)
        )).thenReturn(1500L);

        BenchmarkResultDto result = benchmarkService.runScenario(
                BenchmarkScenario.GIN_FTS,
                999,
                99_999,
                BenchmarkMode.WRITE,
                false,
                null,
                null,
                "курсова робота",
                null,
                null,
                null
        );

        assertEquals(50, result.getIterations());
        assertEquals(5000, result.getWriteRows());
        verify(jdbcTemplate).queryForObject(
                "SELECT setval(?, ?, ?)",
                Long.class,
                "public.blocks_block_id_seq",
                1500L,
                true
        );
    }
}
