package com.r1tokk.backend.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum BenchmarkScenario {

    COMPOSITE_BTREE(
            "Composite B-Tree (blocks: document_id, sort_order)",
            "Batch INSERT у blocks із довільним sort_order (підтримка B-Tree)",
            "blocks",
            "block_id",
            "SELECT * FROM blocks WHERE document_id = ? ORDER BY sort_order",
            "INSERT INTO blocks (document_id, block_type, content, sort_order) " +
                    "SELECT ?, ?, 'bench_block', (g * 37) % 100000 FROM generate_series(1, ?) AS g",
            ManagedIndex.COMPOSITE_BTREE_BLOCKS
    ),
    HASH_EXACT_MATCH(
            "Hash Index (search_history: exact match on search_term)",
            "Batch INSERT нових пошукових запитів у search_history (хешування ключів)",
            "search_history",
            "search_id",
            "SELECT COUNT(*) FROM search_history WHERE search_term = ?",
            "INSERT INTO search_history (user_id, search_term) " +
                    "SELECT ?, ? || '_' || g FROM generate_series(1, ?) AS g",
            ManagedIndex.HASH_SEARCH_HISTORY
    ),
    GIN_FTS(
            "GIN Full-Text Search (blocks: to_tsvector on content)",
            "Batch INSERT текстових блоків у blocks (токенізація to_tsvector + GIN)",
            "blocks",
            "block_id",
            "SELECT document_id FROM blocks WHERE to_tsvector('simple', content) @@ to_tsquery('simple', ?)",
            "INSERT INTO blocks (document_id, block_type, content, sort_order) " +
                    "SELECT ?, ?, 'курсова робота бази даних індекси оптимізація запитів блок ' || g || ' термін_' || (g % 200), g " +
                    "FROM generate_series(1, ?) AS g",
            ManagedIndex.GIN_FTS_BLOCKS
    ),
    LIKE_FTS_BASELINE(
            "Baseline ILIKE (blocks: pattern match without FTS)",
            "Batch UPDATE поля content у blocks (переіндексація GIN без виграшу для ILIKE)",
            "blocks",
            "block_id",
            "SELECT document_id FROM blocks WHERE content ILIKE ?",
            "UPDATE blocks SET content = COALESCE(content, '') || ' bench_' || block_id " +
                    "WHERE block_id IN (SELECT block_id FROM blocks ORDER BY block_id LIMIT ?)",
            ManagedIndex.GIN_FTS_BLOCKS
    ),
    GIN_JSONB(
            "GIN JSONB (documents: containment @> on properties)",
            "Batch INSERT документів із JSONB-метаданими у documents (індексація ключів GIN)",
            "documents",
            "document_id",
            "SELECT title FROM documents WHERE properties @> cast(? as jsonb)",
            "INSERT INTO documents (category_id, author_id, title, properties) " +
                    "SELECT ?, ?, 'Benchmark doc #' || g, " +
                    "jsonb_build_object('status', CASE WHEN g % 2 = 0 THEN 'published' ELSE 'draft' END, " +
                    "'priority', g % 5, 'version', g, 'tag', 'bench_' || (g % 100)) " +
                    "FROM generate_series(1, ?) AS g",
            ManagedIndex.GIN_JSONB_DOCUMENTS
    ),
    BRIN_TIME_RANGE(
            "BRIN Time-Series (audit_logs: range on created_at)",
            "Batch INSERT записів журналу у audit_logs (мінімальні витрати BRIN на діапазони сторінок)",
            "audit_logs",
            "log_id",
            "SELECT * FROM audit_logs WHERE created_at BETWEEN ? AND ?",
            "INSERT INTO audit_logs (document_id, user_id, action) " +
                    "SELECT ?, ?, ? FROM generate_series(1, ?) AS g",
            ManagedIndex.BRIN_AUDIT_LOGS
    ),
    PARTIAL_PDF(
            "Partial Index (attachments: PDF files for document)",
            "Batch INSERT змішаних вкладень (20% PDF / 80% PNG) у attachments (часткова індексація)",
            "attachments",
            "attachment_id",
            "SELECT * FROM attachments WHERE document_id = ? AND mime_type = 'application/pdf'",
            "INSERT INTO attachments (document_id, file_name, mime_type, size_bytes) " +
                    "SELECT ?, 'bench_file_' || g || CASE WHEN g % 5 = 0 THEN '.pdf' ELSE '.png' END, " +
                    "CASE WHEN g % 5 = 0 THEN 'application/pdf' ELSE 'image/png' END, 10240 + g " +
                    "FROM generate_series(1, ?) AS g",
            ManagedIndex.PARTIAL_PDF_ATTACHMENTS
    );

    private final String description;
    private final String writeDescription;
    private final String tableName;
    private final String primaryKeyColumn;
    private final String sqlTemplate;
    private final String writeSqlTemplate;
    private final ManagedIndex managedIndex;

    public String getReadSqlTemplate() {
        return sqlTemplate;
    }
}
