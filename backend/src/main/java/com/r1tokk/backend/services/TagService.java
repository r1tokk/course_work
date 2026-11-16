package com.r1tokk.backend.services;

import com.r1tokk.backend.entities.DocumentTagEntity;
import com.r1tokk.backend.entities.TagEntity;
import com.r1tokk.backend.repositories.DocumentTagRepo;
import com.r1tokk.backend.repositories.TagRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TagService {

    private final TagRepo tagRepo;
    private final DocumentTagRepo documentTagRepo;

    @Transactional(readOnly = true)
    public List<TagEntity> getAllTags() {
        return tagRepo.findAll();
    }

    @Transactional(readOnly = true)
    public List<DocumentTagEntity> getTagsForDocument(Integer documentId) {
        return documentTagRepo.findByDocumentId(documentId);
    }

    @Transactional
    public void assignTagToDocument(Integer documentId, Integer tagId) {
        DocumentTagEntity link = DocumentTagEntity.builder()
                .documentId(documentId)
                .tagId(tagId)
                .build();
        documentTagRepo.save(link);
    }
}