package com.r1tokk.backend.services;

import com.r1tokk.backend.entities.BlockEntity;
import com.r1tokk.backend.entities.DocumentEntity;
import com.r1tokk.backend.repositories.BlockRepo;
import com.r1tokk.backend.repositories.DocumentRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepo documentRepo;
    private final BlockRepo blockRepo;
    private final JdbcTemplate jdbcTemplate;

    @Transactional(readOnly = true)
    public DocumentEntity getDocumentById(Integer documentId) {
        return documentRepo.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document not found"));
    }

    @Transactional(readOnly = true)
    public List<DocumentEntity> getDocumentsByAuthor(UUID authorId) {
        Comparator<LocalDateTime> descNullsLast = Comparator.nullsLast(Comparator.reverseOrder());
        return documentRepo.findByAuthorId(authorId).stream()
                .sorted(Comparator
                        .comparing(
                                (DocumentEntity d) -> d.getUpdatedAt() != null ? d.getUpdatedAt() : d.getCreatedAt(),
                                descNullsLast
                        )
                        .thenComparing(
                                DocumentEntity::getDocumentId,
                                Comparator.nullsLast(Comparator.reverseOrder())
                        ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<DocumentEntity> searchDocumentsByJsonMetadata(String jsonFragment) {
        return documentRepo.findByJsonProperties(jsonFragment);
    }

    @Transactional(readOnly = true)
    public List<DocumentEntity> searchDocumentsByJsonKey(String keyName) {
        return jdbcTemplate.query(
                "SELECT * FROM documents WHERE properties ?? ?",
                new BeanPropertyRowMapper<>(DocumentEntity.class),
                keyName
        );
    }

    @Transactional(readOnly = true)
    public List<BlockEntity> getDocumentContent(Integer documentId) {
        return blockRepo.findByDocumentIdOrderBySortOrderAsc(documentId);
    }
}
