package com.qualiged.document.dto;

import com.qualiged.document.entity.DocumentStatus;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
@JsonInclude(JsonInclude.Include.NON_NULL)
public class DocumentResponse {
    private Long id;
    private String title;
    private String description;
    private String contenu;
    private String type;
    private String author;
    private LocalDateTime dateCreation;
    private DocumentStatus statut;
    private Integer currentVersion;
    private String currentFileName;
    /** Clé objet MinIO (sans préfixe minio:), pour l’UI Storage. */
    private String storageObjectKey;
    private String validationComment;
    private LocalDateTime validationDate;
    private boolean deleted;
    /** Document source si ce fichier provient d'une conversion. */
    private Long sourceDocumentId;
    private String conversionTargetFormat;
    /**
     * MySQL MATCH ... AGAINST relevance when the list was built with full-text search; omitted otherwise.
     */
    private Double relevanceScore;
    private List<DocumentVersionResponse> versions;
}
