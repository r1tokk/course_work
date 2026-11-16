package com.r1tokk.backend.services;

import com.r1tokk.backend.entities.BlockEntity;
import com.r1tokk.backend.entities.DocumentEntity;
import com.r1tokk.backend.repositories.BlockRepo;
import com.r1tokk.backend.repositories.DocumentRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DocumentService {

    private final DocumentRepo documentRepo;
    private final BlockRepo blockRepo;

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
    public List<BlockEntity> getDocumentContent(Integer documentId) {
        return blockRepo.findByDocumentIdOrderBySortOrderAsc(documentId);
    }
}