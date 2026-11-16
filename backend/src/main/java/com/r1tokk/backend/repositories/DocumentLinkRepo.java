package com.r1tokk.backend.repositories;

import com.r1tokk.backend.entities.DocumentLinkEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DocumentLinkRepo extends JpaRepository<DocumentLinkEntity, Object> {
    List<DocumentLinkEntity> findByTargetDocId(Integer targetDocId);
    List<DocumentLinkEntity> findBySourceDocId(Integer sourceDocId);
}