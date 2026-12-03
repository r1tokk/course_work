package com.r1tokk.backend.services;

import com.r1tokk.backend.dto.DocumentAuditLogDto;
import com.r1tokk.backend.entities.AuditLogEntity;
import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.repositories.AuditLogRepo;
import com.r1tokk.backend.repositories.UserRepo;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AuditLogServiceTest {

    @Mock
    private AuditLogRepo auditLogRepo;

    @Mock
    private UserRepo userRepo;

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

    @Test
    void getLogsForDocumentSortsNewestFirstAndEnrichesUserDetails() {
        UUID userId = UUID.randomUUID();
        AuditLogEntity older = AuditLogEntity.builder()
                .logId(10L)
                .documentId(5)
                .userId(userId)
                .action("CREATE")
                .createdAt(LocalDateTime.of(2026, 1, 1, 12, 0))
                .build();
        AuditLogEntity newer = AuditLogEntity.builder()
                .logId(11L)
                .documentId(5)
                .userId(userId)
                .action("UPDATE")
                .createdAt(LocalDateTime.of(2026, 1, 2, 12, 0))
                .build();

        UserEntity author = UserEntity.builder()
                .userId(userId)
                .username("dmytro")
                .email("dmytro@example.com")
                .build();

        when(auditLogRepo.findByDocumentId(5)).thenReturn(List.of(older, newer));
        when(userRepo.findAllById(Set.of(userId))).thenReturn(List.of(author));

        List<DocumentAuditLogDto> result = auditLogService.getLogsForDocument(5);
        assertEquals(2, result.size());
        assertEquals(11L, result.get(0).getLogId());
        assertEquals("UPDATE", result.get(0).getAction());
        assertEquals("dmytro", result.get(0).getUsername());
        assertEquals("dmytro@example.com", result.get(0).getUserEmail());
        assertEquals(10L, result.get(1).getLogId());

        when(auditLogRepo.findByDocumentId(99)).thenReturn(List.of());
        assertTrue(auditLogService.getLogsForDocument(99).isEmpty());
    }
}
