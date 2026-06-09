package com.qualiged.document.entity;

import jakarta.persistence.Column;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "document_versions")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentVersion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "document_id", nullable = false)
    private Document document;

    @Column(nullable = false)
    private Integer versionNumber;

    @Column(nullable = false)
    private String fileName;

    @Column(nullable = false)
    private String author;

    @Column(nullable = false)
    private String storedPath;

    @Column(nullable = false)
    private LocalDateTime uploadedAt;

    @Column(name = "version_origin")
    @Enumerated(EnumType.STRING)
    private VersionOrigin versionOrigin;

    /** Format cible lorsque la version provient d'une conversion (ex. PDF, DOCX). */
    @Column(name = "conversion_target_format")
    private String conversionTargetFormat;

    /** Numéro de version source ayant servi de base à cette version dérivée. */
    @Column(name = "derived_from_version_number")
    private Integer derivedFromVersionNumber;

    // Backward compatibility for legacy schema variants requiring created_at.
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    // Backward compatibility for legacy schema variants requiring date_creation.
    @Column(name = "date_creation")
    private LocalDateTime legacyDateCreation;

    // Backward compatibility for legacy schema variants requiring status.
    @Column(name = "status")
    private String legacyStatus;

    // Backward compatibility for legacy schema variants requiring title.
    @Column(name = "title")
    private String legacyTitle;

    // Backward compatibility for legacy schema variants requiring type.
    @Column(name = "type")
    private String legacyType;

    @PrePersist
    @PreUpdate
    private void syncCreatedAtColumns() {
        if (uploadedAt == null && createdAt != null) {
            uploadedAt = createdAt;
        }
        if (createdAt == null && uploadedAt != null) {
            createdAt = uploadedAt;
        }
        if (legacyDateCreation == null && uploadedAt != null) {
            legacyDateCreation = uploadedAt;
        }
        if (uploadedAt == null && legacyDateCreation != null) {
            uploadedAt = legacyDateCreation;
        }
        if (createdAt == null && legacyDateCreation != null) {
            createdAt = legacyDateCreation;
        }
        if (legacyDateCreation == null && createdAt != null) {
            legacyDateCreation = createdAt;
        }
        if (legacyStatus == null && document != null && document.getStatut() != null) {
            legacyStatus = document.getStatut().name();
        }
        if (legacyTitle == null) {
            if (document != null && document.getTitle() != null) {
                legacyTitle = document.getTitle();
            } else if (fileName != null) {
                legacyTitle = fileName;
            }
        }
        if (legacyType == null && document != null && document.getType() != null) {
            legacyType = document.getType();
        }
    }
}
