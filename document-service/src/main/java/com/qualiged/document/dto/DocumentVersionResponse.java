package com.qualiged.document.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class DocumentVersionResponse {
    private Long id;
    private Integer versionNumber;
    private String fileName;
    private LocalDateTime uploadedAt;
}
