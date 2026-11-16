package com.r1tokk.backend.entities;

import jakarta.persistence.*;
import lombok.*;
import java.io.Serializable;

@Data @NoArgsConstructor @AllArgsConstructor
class DocumentLinkEntityId implements Serializable {
    private Integer sourceDocId;
    private Integer targetDocId;
}

@Entity
@Table(name = "document_links")
@IdClass(DocumentLinkEntityId.class)
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class DocumentLinkEntity {
    @Id
    @Column(name = "source_doc_id")
    private Integer sourceDocId;

    @Id
    @Column(name = "target_doc_id")
    private Integer targetDocId;

    @Column(name = "link_type", length = 20, nullable = false)
    private String linkType;
}
