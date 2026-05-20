package com.qualiged.metadata.dto.response;

import com.qualiged.metadata.entity.enums.Status;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO for Aspect
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AspectResponse {

    private Long id;
    private String technicalName;
    private String displayName;
    private String description;
    private Status status;
    private Boolean isActive;
    private String icon;
    private String color;
    private String modelTechnicalName;
    private List<AspectFieldResponse> fields;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private String createdBy;
}
