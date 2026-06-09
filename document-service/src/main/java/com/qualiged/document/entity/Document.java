package com.qualiged.document.entity;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "documents")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "owner_id", nullable = false)
    private Long userId;

    // Backward compatibility for legacy schema variants that still enforce user_id.
    @Column(name = "user_id")
    private Long legacyUserId;

    @Column(nullable = false)
    private String title;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(name = "contenu", columnDefinition = "LONGTEXT")
    private String contenu;

    @Column(nullable = false)
    private String type;

    @Column(nullable = false)
    private String author;

    @Column(nullable = false)
    private LocalDateTime dateCreation;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private DocumentStatus statut;

    @Column(nullable = false)
    private Integer currentVersion;

    @Column
    private String currentFileName;

    @Column
    private String currentStoredPath;

    @Column
    private String validationComment;

    @Column
    private LocalDateTime validationDate;

    @Column(nullable = false)
    @Builder.Default
    private boolean deleted = false;

    /** @deprecated Ancien modèle : document enfant de conversion. Les nouvelles conversions créent une version sur le document parent. */
    @Column(name = "source_document_id")
    private Long sourceDocumentId;

    /** Format cible de la conversion (PDF, DOCX, XLSX). */
    @Column(name = "conversion_target_format", length = 16)
    private String conversionTargetFormat;

    @OneToMany(mappedBy = "document", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("versionNumber DESC")
    @Builder.Default
    private List<DocumentVersion> versions = new ArrayList<>();

    @PrePersist
    @PreUpdate
    private void syncOwnerColumns() {
        if (userId == null && legacyUserId != null) {
            userId = legacyUserId;
        }
        if (legacyUserId == null && userId != null) {
            legacyUserId = userId;
        }
    }
}
