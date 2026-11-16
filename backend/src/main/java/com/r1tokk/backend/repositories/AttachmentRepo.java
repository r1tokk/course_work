package com.r1tokk.backend.repositories;

import com.r1tokk.backend.entities.AttachmentEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AttachmentRepo extends JpaRepository<AttachmentEntity, Integer> {
    List<AttachmentEntity> findByDocumentId(Integer documentId);
    List<AttachmentEntity> findByDocumentIdAndMimeType(Integer documentId, String mimeType);
}