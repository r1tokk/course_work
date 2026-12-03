package com.r1tokk.backend.services;

import com.r1tokk.backend.entities.BlockEntity;
import com.r1tokk.backend.entities.DocumentEntity;
import com.r1tokk.backend.repositories.BlockRepo;
import com.r1tokk.backend.repositories.DocumentRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("unchecked")
class DocumentServiceTest {

    @Mock
    private DocumentRepo documentRepo;

    @Mock
    private BlockRepo blockRepo;

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private DocumentService documentService;

    @Test
    void getDocumentByIdReturnsEntityOrThrowsWhenMissing() {
        DocumentEntity doc = DocumentEntity.builder().documentId(10).title("Guide").build();
        when(documentRepo.findById(10)).thenReturn(Optional.of(doc));
        when(documentRepo.findById(999)).thenReturn(Optional.empty());

        assertEquals("Guide", documentService.getDocumentById(10).getTitle());
        assertThrows(RuntimeException.class, () -> documentService.getDocumentById(999));
    }

    @Test
    void getDocumentsByAuthorReturnsSortedDocumentsNewestFirst() {
        UUID authorId = UUID.randomUUID();
        DocumentEntity older = DocumentEntity.builder()
                .documentId(1)
                .authorId(authorId)
                .title("Older")
                .createdAt(LocalDateTime.of(2026, 1, 1, 10, 0))
                .build();
        DocumentEntity newer = DocumentEntity.builder()
                .documentId(2)
                .authorId(authorId)
                .title("Newer")
                .createdAt(LocalDateTime.of(2026, 2, 1, 10, 0))
                .build();

        when(documentRepo.findByAuthorId(authorId)).thenReturn(List.of(older, newer));

        List<DocumentEntity> result = documentService.getDocumentsByAuthor(authorId);
        assertEquals(2, result.size());
        assertEquals(2, result.get(0).getDocumentId());
        assertEquals(1, result.get(1).getDocumentId());
    }

    @Test
    void searchAndBlocksMethodsDelegateCorrectly() {
        DocumentEntity doc = DocumentEntity.builder().documentId(1).title("Doc").build();
        BlockEntity block = BlockEntity.builder().blockId(5).documentId(1).sortOrder(1).content("Hello").build();

        when(documentRepo.findByJsonProperties("{\"status\":\"published\"}")).thenReturn(List.of(doc));
        when(jdbcTemplate.query(eq("SELECT * FROM documents WHERE properties ?? ?"), any(RowMapper.class), eq("status")))
                .thenReturn(List.of(doc));
        when(blockRepo.findByDocumentIdOrderBySortOrderAsc(1)).thenReturn(List.of(block));

        assertEquals(1, documentService.searchDocumentsByJsonMetadata("{\"status\":\"published\"}").size());
        assertEquals(1, documentService.searchDocumentsByJsonKey("status").size());
        assertEquals(1, documentService.getDocumentContent(1).size());
    }
}
