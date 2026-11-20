package com.r1tokk.backend.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum BenchmarkScenario {

    COMPOSITE_BTREE(
            "Composite B-Tree (blocks: document_id, sort_order)",
            "blocks",
            "SELECT * FROM blocks WHERE document_id = ? ORDER BY sort_order"
    ),
    HASH_EXACT_MATCH(
            "Hash Index (search_history: exact match on search_term)",
            "search_history",
            "SELECT COUNT(*) FROM search_history WHERE search_term = ?"
    ),
    GIN_FTS(
            "GIN Full-Text Search (blocks: to_tsvector on content)",
            "blocks",
            "SELECT document_id FROM blocks WHERE to_tsvector('simple', content) @@ to_tsquery('simple', ?)"
    ),
    LIKE_FTS_BASELINE(
            "Baseline ILIKE (blocks: pattern match without FTS)",
            "blocks",
            "SELECT document_id FROM blocks WHERE content ILIKE ?"
    ),
    GIN_JSONB(
            "GIN JSONB (documents: containment @> on properties)",
            "documents",
            "SELECT title FROM documents WHERE properties @> cast(? as jsonb)"
    ),
    BRIN_TIME_RANGE(
            "BRIN Time-Series (audit_logs: range on created_at)",
            "audit_logs",
            "SELECT * FROM audit_logs WHERE created_at BETWEEN ? AND ?"
    ),
    PARTIAL_PDF(
            "Partial Index (attachments: PDF files for document)",
            "attachments",
            "SELECT * FROM attachments WHERE document_id = ? AND mime_type = 'application/pdf'"
    );

    private final String description;
    private final String tableName;
    private final String sqlTemplate;
}