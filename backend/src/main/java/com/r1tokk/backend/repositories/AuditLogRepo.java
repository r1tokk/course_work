package com.r1tokk.backend.repositories;

import com.r1tokk.backend.entities.AuditLogEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDateTime;
import java.util.List;

public interface AuditLogRepo extends JpaRepository<AuditLogEntity, Long> {
    List<AuditLogEntity> findByCreatedAtBetween(LocalDateTime start, LocalDateTime end);
    List<AuditLogEntity> findByDocumentId(Integer documentId);
}