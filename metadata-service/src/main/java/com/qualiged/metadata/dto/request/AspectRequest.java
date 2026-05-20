package com.qualiged.metadata.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.util.List;

/**
 * Request DTO for creating/updating Aspect
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AspectRequest {

    @NotBlank(message = "Technical name is required")
    private String technicalName;

    @NotBlank(message = "Display name is required")
    private String displayName;

    private String description;

    private String status;

    private Boolean isActive;

    private String icon;

    private String color;

    @NotBlank(message = "Model name is required")
    private String modelTechnicalName;

    private List<AspectFieldRequest> fields;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class AspectFieldRequest {
        private String fieldName;
        private String label;
        private String placeholder;
        private String dataType;
        private String uiComponent;
        private Boolean required;
        private Boolean searchable;
        private Boolean filterable;
        private String defaultValue;
        private String regex;
        private Integer displayOrder;
        private String section;
        private List<String> options;
    }
}
