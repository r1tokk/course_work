package com.r1tokk.backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DocumentAuditLogDto {
    private Long logId;
    private Integer documentId;
    private UUID userId;
    private String username;
    private String userEmail;
    private String action;
    private LocalDateTime createdAt;
}
