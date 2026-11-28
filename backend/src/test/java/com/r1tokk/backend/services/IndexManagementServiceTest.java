package com.r1tokk.backend.services;

import com.r1tokk.backend.dto.IndexInfoDto;
import com.r1tokk.backend.dto.ManagedIndex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IndexManagementServiceTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private IndexManagementService indexManagementService;

    @Test
    void ensureAllIndexesExistCreatesMissingIndexesAndAnalyzesDistinctTables() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Boolean.class), anyString()))
                .thenAnswer(inv -> {
                    String idxName = inv.getArgument(2, String.class);
                    return !idxName.equals(ManagedIndex.COMPOSITE_BTREE_BLOCKS.getIndexName())
                            && !idxName.equals(ManagedIndex.GIN_FTS_BLOCKS.getIndexName());
                });

        indexManagementService.ensureAllIndexesExist();

        verify(jdbcTemplate).execute(ManagedIndex.COMPOSITE_BTREE_BLOCKS.getCreateSql());
        verify(jdbcTemplate).execute(ManagedIndex.GIN_FTS_BLOCKS.getCreateSql());
        // Both indexes belong to "blocks", so ANALYZE blocks should execute only once
        verify(jdbcTemplate, times(1)).execute("ANALYZE blocks");
    }

    @Test
    void ensureIndexExistsHandlesNullPresentAndMissingCases() {
        indexManagementService.ensureIndexExists(null);
        verifyNoInteractions(jdbcTemplate);

        when(jdbcTemplate.queryForObject(anyString(), eq(Boolean.class), eq("idx_audit_logs_created_at_brin")))
                .thenReturn(false);

        indexManagementService.ensureIndexExists(ManagedIndex.BRIN_AUDIT_LOGS);

        verify(jdbcTemplate).execute(ManagedIndex.BRIN_AUDIT_LOGS.getCreateSql());
        verify(jdbcTemplate).execute("ANALYZE audit_logs");
    }

    @Test
    void getIndexStatusAndGetAllIndexesStatusPopulateSizesAppropriately() {
        when(jdbcTemplate.queryForObject(anyString(), eq(Boolean.class), anyString()))
                .thenAnswer(inv -> inv.getArgument(2, String.class).equals("idx_blocks_doc_sort"));
        lenient().when(jdbcTemplate.queryForObject(eq("SELECT pg_relation_size(to_regclass(?))"), eq(Long.class), anyString()))
                .thenReturn(65536L);
        lenient().when(jdbcTemplate.queryForObject(eq("SELECT pg_size_pretty(pg_relation_size(to_regclass(?)))"), eq(String.class), anyString()))
                .thenReturn("64 kB");

        IndexInfoDto existing = indexManagementService.getIndexStatus(ManagedIndex.COMPOSITE_BTREE_BLOCKS);
        assertTrue(existing.isExists());
        assertEquals(65536L, existing.getIndexSizeBytes());
        assertEquals("64 kB", existing.getIndexSizePretty());

        IndexInfoDto missing = indexManagementService.getIndexStatus(ManagedIndex.HASH_SEARCH_HISTORY);
        assertFalse(missing.isExists());
        assertNull(missing.getIndexSizeBytes());
        assertNull(missing.getIndexSizePretty());
        assertEquals("64 kB", missing.getTableSizePretty());

        List<IndexInfoDto> all = indexManagementService.getAllIndexesStatus();
        assertEquals(ManagedIndex.values().length, all.size());
    }
}
