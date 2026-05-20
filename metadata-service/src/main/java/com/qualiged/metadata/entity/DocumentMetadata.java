package com.qualiged.metadata.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Document Metadata entity - stores actual metadata values for documents
 */
@Entity
@Table(name = "document_metadata", indexes = {
    @Index(name = "idx_doc_metadata_document", columnList = "documentId"),
    @Index(name = "idx_doc_metadata_field", columnList = "fieldId"),
    @Index(name = "idx_doc_metadata_doc_field", columnList = "documentId, fieldId")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentMetadata {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String documentId;

    @Column(nullable = false)
    private Long fieldId;

    @Column(nullable = false, length = 100)
    private String fieldName;

    @Column(columnDefinition = "TEXT")
    private String value;

    @Column(columnDefinition = "TEXT")
    private String valueHistory; // JSON array of previous values

    @Column
    private Integer version;

    @Column(nullable = false)
    @Builder.Default
    private Boolean isLatest = true;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private String createdBy;
}
