package com.r1tokk.backend.services;

import com.r1tokk.backend.entities.AuditLogEntity;
import com.r1tokk.backend.repositories.AuditLogRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepo auditLogRepo;

    @Transactional(readOnly = true)
    public List<AuditLogEntity> getLogsInTimeframe(LocalDateTime start, LocalDateTime end) {
        // Leverages the BRIN index on created_at
        return auditLogRepo.findByCreatedAtBetween(start, end);
    }
}