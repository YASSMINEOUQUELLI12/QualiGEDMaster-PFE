package com.qualiged.document.dto;

import com.qualiged.document.entity.DocumentStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class DocumentResponse {
    private Long id;
    private String title;
    private String type;
    private String author;
    private LocalDateTime dateCreation;
    private DocumentStatus statut;
    private Integer currentVersion;
    private String currentFileName;
    private String validationComment;
    private LocalDateTime validationDate;
    private boolean deleted;
    private List<DocumentVersionResponse> versions;
}
