package com.r1tokk.backend.entities;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "search_history")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class SearchHistoryEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "search_id")
    private Long searchId;

    @Column(name = "user_id")
    private UUID userId;

    @Column(name = "search_term", length = 255, nullable = false)
    private String searchTerm;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;
}
