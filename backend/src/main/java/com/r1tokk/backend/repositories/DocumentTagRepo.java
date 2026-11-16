package com.r1tokk.backend.repositories;

import com.r1tokk.backend.entities.DocumentTagEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DocumentTagRepo extends JpaRepository<DocumentTagEntity, Object> {
    List<DocumentTagEntity> findByDocumentId(Integer documentId);
    List<DocumentTagEntity> findByTagId(Integer tagId);
}