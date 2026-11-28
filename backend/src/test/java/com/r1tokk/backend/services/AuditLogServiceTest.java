package com.r1tokk.backend.services;

import com.r1tokk.backend.entities.AuditLogEntity;
import com.r1tokk.backend.repositories.AuditLogRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    private AuditLogRepo auditLogRepo;

    @InjectMocks
    private AuditLogService auditLogService;

    @Test
    void getLogsInTimeframeReturnsMatchingEntries() {
        LocalDateTime start = LocalDateTime.of(2026, 1, 1, 0, 0);
        LocalDateTime end = LocalDateTime.of(2026, 1, 7, 0, 0);
        AuditLogEntity log = AuditLogEntity.builder().logId(1L).action("VIEW").createdAt(start.plusHours(2)).build();

        when(auditLogRepo.findByCreatedAtBetween(start, end)).thenReturn(List.of(log));

        List<AuditLogEntity> result = auditLogService.getLogsInTimeframe(start, end);
        assertEquals(1, result.size());
        assertEquals("VIEW", result.get(0).getAction());
    }
}
