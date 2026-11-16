package com.r1tokk.backend.services;

import com.r1tokk.backend.entities.DocumentLinkEntity;
import com.r1tokk.backend.repositories.DocumentLinkRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class DocumentLinkService {

    private final DocumentLinkRepo documentLinkRepo;

    @Transactional(readOnly = true)
    public List<DocumentLinkEntity> getIncomingLinks(Integer targetDocId) {
        return documentLinkRepo.findByTargetDocId(targetDocId);
    }

    @Transactional(readOnly = true)
    public List<DocumentLinkEntity> getOutgoingLinks(Integer sourceDocId) {
        return documentLinkRepo.findBySourceDocId(sourceDocId);
    }

    @Transactional
    public void createLink(Integer sourceId, Integer targetId, String type) {
        DocumentLinkEntity link = DocumentLinkEntity.builder()
                .sourceDocId(sourceId)
                .targetDocId(targetId)
                .linkType(type)
                .build();
        documentLinkRepo.save(link);
    }
}