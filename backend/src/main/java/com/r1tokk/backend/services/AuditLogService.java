package com.r1tokk.backend.services;

import com.r1tokk.backend.dto.DocumentAuditLogDto;
import com.r1tokk.backend.entities.AuditLogEntity;
import com.r1tokk.backend.entities.UserEntity;
import com.r1tokk.backend.repositories.AuditLogRepo;
import com.r1tokk.backend.repositories.UserRepo;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AuditLogService {

    private final AuditLogRepo auditLogRepo;
    private final UserRepo userRepo;

    @Transactional(readOnly = true)
    public List<AuditLogEntity> getLogsInTimeframe(LocalDateTime start, LocalDateTime end) {
        // Leverages the BRIN index on created_at
        return auditLogRepo.findByCreatedAtBetween(start, end);
    }

    @Transactional
    public AuditLogEntity logDocumentAction(Integer documentId, UUID userId, String action) {
        AuditLogEntity entry = AuditLogEntity.builder()
                .documentId(documentId)
                .userId(userId)
                .action(action)
                .build();
        return auditLogRepo.save(entry);
    }

    @Transactional(readOnly = true)
    public List<DocumentAuditLogDto> getLogsForDocument(Integer documentId) {
        List<AuditLogEntity> logs = auditLogRepo.findByDocumentId(documentId);
        if (logs.isEmpty()) {
            return List.of();
        }

        Set<UUID> userIds = logs.stream()
                .map(AuditLogEntity::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<UUID, UserEntity> usersById = userIds.isEmpty()
                ? Map.of()
                : userRepo.findAllById(userIds).stream()
                        .collect(Collectors.toMap(UserEntity::getUserId, Function.identity(), (a, b) -> a));

        Comparator<AuditLogEntity> newestFirst = Comparator
                .comparing(AuditLogEntity::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                .thenComparing(AuditLogEntity::getLogId, Comparator.nullsLast(Comparator.reverseOrder()));

        return logs.stream()
                .sorted(newestFirst)
                .map(log -> {
                    UserEntity author = log.getUserId() != null ? usersById.get(log.getUserId()) : null;
                    return DocumentAuditLogDto.builder()
                            .logId(log.getLogId())
                            .documentId(log.getDocumentId())
                            .userId(log.getUserId())
                            .username(author != null ? author.getUsername() : null)
                            .userEmail(author != null ? author.getEmail() : null)
                            .action(log.getAction())
                            .createdAt(log.getCreatedAt())
                            .build();
                })
                .toList();
    }
}
