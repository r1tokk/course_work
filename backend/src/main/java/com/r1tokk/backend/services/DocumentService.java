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

import java.util.List;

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