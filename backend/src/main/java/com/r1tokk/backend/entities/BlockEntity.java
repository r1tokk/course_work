package com.r1tokk.backend.entities;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "blocks")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BlockEntity {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "block_id")
    private Integer blockId;

    @Column(name = "document_id")
    private Integer documentId;

    @Column(name = "block_type", length = 20, nullable = false)
    private String blockType;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder;
}
