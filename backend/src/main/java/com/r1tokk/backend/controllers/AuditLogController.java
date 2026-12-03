package com.r1tokk.backend.controllers;

import com.r1tokk.backend.dto.DocumentAuditLogDto;
import com.r1tokk.backend.entities.AuditLogEntity;
import com.r1tokk.backend.services.AuditLogService;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/audit-logs")
@RequiredArgsConstructor
public class AuditLogController {

    private final AuditLogService auditLogService;

    @GetMapping
    public ResponseEntity<List<AuditLogEntity>> getLogs(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime start,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime end) {

        // Example: /api/v1/audit-logs?start=2026-01-01T00:00:00&end=2026-12-31T23:59:59
        return ResponseEntity.ok(auditLogService.getLogsInTimeframe(start, end));
    }

    @GetMapping("/document/{documentId}")
    public ResponseEntity<List<DocumentAuditLogDto>> getLogsForDocument(@PathVariable Integer documentId) {
        return ResponseEntity.ok(auditLogService.getLogsForDocument(documentId));
    }
}
