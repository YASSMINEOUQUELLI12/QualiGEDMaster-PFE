package com.qualiged.metadata.dto.response;

import com.qualiged.metadata.entity.enums.Status;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO for MetadataModel
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MetadataModelResponse {

    private Long id;
    private String technicalName;
    private String namespace;
    private String description;
    private String version;
    private Status status;
    private Boolean isActive;
    private Boolean isSystem;
    private Long parentModelId;
    private String parentModelName;
    private List<String> contentTypes;
    private List<String> aspects;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
    private String updatedBy;
}
