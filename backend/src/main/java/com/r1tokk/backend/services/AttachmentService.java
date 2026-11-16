package com.r1tokk.backend.services;

import com.r1tokk.backend.entities.AttachmentEntity;
import com.r1tokk.backend.repositories.AttachmentRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AttachmentService {

    private final AttachmentRepo attachmentRepo;

    @Transactional(readOnly = true)
    public List<AttachmentEntity> getDocumentAttachments(Integer documentId) {
        return attachmentRepo.findByDocumentId(documentId);
    }

    @Transactional(readOnly = true)
    public List<AttachmentEntity> getPdfAttachments(Integer documentId) {
        return attachmentRepo.findByDocumentIdAndMimeType(documentId, "application/pdf");
    }
}