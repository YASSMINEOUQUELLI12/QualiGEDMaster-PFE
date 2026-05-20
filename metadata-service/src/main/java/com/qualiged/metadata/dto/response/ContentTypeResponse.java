package com.qualiged.metadata.dto.response;

import com.qualiged.metadata.entity.enums.Status;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO for ContentType
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ContentTypeResponse {

    private Long id;
    private String technicalName;
    private String displayName;
    private String description;
    private Status status;
    private Boolean isActive;
    private String icon;
    private String color;
    private Integer displayOrder;
    private Long parentTypeId;
    private String parentTypeName;
    private String modelTechnicalName;
    private List<MetadataFieldResponse> fields;
    private List<AspectResponse> aspects;
    private List<FormSectionResponse> sections;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
}
