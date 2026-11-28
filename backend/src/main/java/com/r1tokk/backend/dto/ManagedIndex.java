package com.r1tokk.backend.dto;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public enum ManagedIndex {

    COMPOSITE_BTREE_BLOCKS(
            "idx_blocks_doc_sort",
            "blocks",
            "B-Tree (Composite)",
            "CREATE INDEX IF NOT EXISTS idx_blocks_doc_sort ON blocks (document_id, sort_order)",
            "Composite B-Tree on blocks(document_id, sort_order) to eliminate Sort"
    ),
    HASH_SEARCH_HISTORY(
            "idx_search_history_term_hash",
            "search_history",
            "Hash",
            "CREATE INDEX IF NOT EXISTS idx_search_history_term_hash ON search_history USING HASH (search_term)",
            "Hash index on search_history(search_term) for exact equality (=)"
    ),
    GIN_FTS_BLOCKS(
            "idx_blocks_content_fts",
            "blocks",
            "GIN (Full-Text Search)",
            "CREATE INDEX IF NOT EXISTS idx_blocks_content_fts ON blocks USING GIN (to_tsvector('simple', content))",
            "GIN expression index on blocks content for full-text search"
    ),
    GIN_JSONB_DOCUMENTS(
            "idx_documents_properties_gin",
            "documents",
            "GIN (JSONB)",
            "CREATE INDEX IF NOT EXISTS idx_documents_properties_gin ON documents USING GIN (properties)",
            "GIN index (jsonb_ops) on documents(properties) for @> and ? operators"
    ),
    BRIN_AUDIT_LOGS(
            "idx_audit_logs_created_at_brin",
            "audit_logs",
            "BRIN",
            "CREATE INDEX IF NOT EXISTS idx_audit_logs_created_at_brin ON audit_logs USING BRIN (created_at)",
            "BRIN index on time-ordered audit_logs(created_at)"
    ),
    PARTIAL_PDF_ATTACHMENTS(
            "idx_attachments_pdf_partial",
            "attachments",
            "Partial B-Tree",
            "CREATE INDEX IF NOT EXISTS idx_attachments_pdf_partial ON attachments (document_id) WHERE mime_type = 'application/pdf'",
            "Partial index on attachments(document_id) for PDF files only"
    ),
    GIST_CATEGORIES_PATH(
            "idx_categories_path_gist",
            "categories",
            "GiST (ltree)",
            "CREATE INDEX IF NOT EXISTS idx_categories_path_gist ON categories USING GIST (path)",
            "GiST index on categories(path) for hierarchical ltree queries"
    );

    private final String indexName;
    private final String tableName;
    private final String indexType;
    private final String createSql;
    private final String description;
}