package com.r1tokk.backend.services;

import com.r1tokk.backend.dto.CreateDocumentRequestDto;
import com.r1tokk.backend.dto.DocumentBlockInputDto;
import com.r1tokk.backend.entities.BlockEntity;
import com.r1tokk.backend.entities.DocumentEntity;
import com.r1tokk.backend.entities.DocumentTagEntity;
import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.entities.UserGroup;
import com.r1tokk.backend.exceptions.AuthException;
import com.r1tokk.backend.repositories.BlockRepo;
import com.r1tokk.backend.repositories.DocumentRepo;
import com.r1tokk.backend.repositories.DocumentTagRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private static final Set<String> ALLOWED_BLOCK_TYPES = Set.of("H1", "H2", "H3", "TEXT", "CODE", "QUOTE");

    private final DocumentRepo documentRepo;
    private final BlockRepo blockRepo;
    private final DocumentTagRepo documentTagRepo;
    private final AuditLogService auditLogService;
    private final JdbcTemplate jdbcTemplate;

    @Transactional
    public DocumentEntity createDocument(CreateDocumentRequestDto request, UUID authorId) {
        if (request == null || request.getTitle() == null || request.getTitle().isBlank()) {
            throw new IllegalArgumentException("Назва документа є обов'язковою");
        }

        String normalizedProps = normalizeJsonProperties(request.getProperties());

        DocumentEntity doc = DocumentEntity.builder()
                .title(request.getTitle().trim())
                .categoryId(request.getCategoryId())
                .authorId(authorId)
                .properties(normalizedProps)
                .build();

        DocumentEntity savedDoc = documentRepo.save(doc);
        Integer docId = savedDoc.getDocumentId();

        saveDocumentBlocks(docId, request.getBlocks());

        if (request.getTagIds() != null && !request.getTagIds().isEmpty()) {
            Set<Integer> uniqueTagIds = new LinkedHashSet<>(request.getTagIds());
            List<DocumentTagEntity> tagLinks = uniqueTagIds.stream()
                    .filter(tagId -> tagId != null)
                    .map(tagId -> DocumentTagEntity.builder()
                            .documentId(docId)
                            .tagId(tagId)
                            .build())
                    .toList();
            if (!tagLinks.isEmpty()) {
                documentTagRepo.saveAll(tagLinks);
            }
        }

        auditLogService.logDocumentAction(docId, authorId, "CREATE");
        return savedDoc;
    }

    @Transactional
    public DocumentEntity updateDocument(Integer documentId, CreateDocumentRequestDto request, UserEntity actor) {
        if (actor == null || actor.getUserId() == null) {
            throw new AuthException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        if (request == null || request.getTitle() == null || request.getTitle().isBlank()) {
            throw new IllegalArgumentException("Назва документа є обов'язковою");
        }

        DocumentEntity existing = documentRepo.findById(documentId)
                .orElseThrow(() -> new IllegalArgumentException("Документ не знайдено"));

        boolean isOwner = existing.getAuthorId() != null && existing.getAuthorId().equals(actor.getUserId());
        boolean isAdmin = actor.getUserGroup() == UserGroup.ADMIN;
        if (!isOwner && !isAdmin) {
            throw new AuthException(HttpStatus.FORBIDDEN, "Редагувати документ може лише автор або адміністратор");
        }

        existing.setTitle(request.getTitle().trim());
        existing.setCategoryId(request.getCategoryId());
        existing.setProperties(normalizeJsonProperties(request.getProperties()));
        existing.setUpdatedAt(LocalDateTime.now());

        DocumentEntity saved = documentRepo.save(existing);

        if (request.getBlocks() != null) {
            blockRepo.deleteByDocumentId(documentId);
            saveDocumentBlocks(documentId, request.getBlocks());
        }

        auditLogService.logDocumentAction(documentId, actor.getUserId(), "UPDATE");
        return saved;
    }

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

    private void saveDocumentBlocks(Integer documentId, List<DocumentBlockInputDto> blockInputs) {
        if (blockInputs == null || blockInputs.isEmpty()) {
            return;
        }
        List<BlockEntity> entities = new ArrayList<>();
        int order = 1;
        for (DocumentBlockInputDto input : blockInputs) {
            if (input == null || input.getContent() == null || input.getContent().isBlank()) {
                continue;
            }
            String rawType = input.getBlockType() != null ? input.getBlockType().trim().toUpperCase() : "TEXT";
            String safeType = ALLOWED_BLOCK_TYPES.contains(rawType) ? rawType : "TEXT";
            int sortOrder = input.getSortOrder() != null ? input.getSortOrder() : order;
            entities.add(BlockEntity.builder()
                    .documentId(documentId)
                    .blockType(safeType)
                    .content(input.getContent())
                    .sortOrder(sortOrder)
                    .build());
            order++;
        }
        if (!entities.isEmpty()) {
            blockRepo.saveAll(entities);
        }
    }

    private String normalizeJsonProperties(String rawProps) {
        if (rawProps == null || rawProps.isBlank()) {
            return "{\"status\": \"published\", \"version\": 1}";
        }
        String trimmed = rawProps.trim();
        if (!(trimmed.startsWith("{") && trimmed.endsWith("}"))) {
            throw new IllegalArgumentException("Поле властивостей JSONB повинно бути JSON-об'єктом");
        }
        return trimmed;
    }
}
