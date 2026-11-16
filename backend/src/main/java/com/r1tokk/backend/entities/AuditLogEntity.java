package com.r1tokk.backend.entities;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "audit_logs")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditLogEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "log_id")
    private Long logId;

    @Column(name = "document_id")
    private Integer documentId;

    @Column(name = "user_id")
    private UUID userId;

    @Column(length = 20, nullable = false)
    private String action;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;
}
