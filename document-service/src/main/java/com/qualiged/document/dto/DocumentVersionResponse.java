package com.qualiged.document.dto;

import com.qualiged.document.entity.VersionOrigin;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class DocumentVersionResponse {
    private Long id;
    private Integer versionNumber;
    private String fileName;
    private String author;
    private LocalDateTime uploadedAt;
    private VersionOrigin versionOrigin;
    private String conversionTargetFormat;
    private Integer derivedFromVersionNumber;
}
