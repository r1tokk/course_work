package com.r1tokk.backend.entities;

import jakarta.persistence.*;
import lombok.*;
import java.io.Serializable;

@Data @NoArgsConstructor @AllArgsConstructor
class DocumentTagEntityId implements Serializable {
    private Integer documentId;
    private Integer tagId;
}

@Entity
@Table(name = "document_tags")
@IdClass(DocumentTagEntityId.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DocumentTagEntity {
    @Id
    @Column(name = "document_id")
    private Integer documentId;

    @Id
    @Column(name = "tag_id")
    private Integer tagId;
}
