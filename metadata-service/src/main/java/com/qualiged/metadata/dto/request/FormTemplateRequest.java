package com.qualiged.metadata.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.util.List;

/**
 * Request DTO for form template
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FormTemplateRequest {

    @NotBlank(message = "Template name is required")
    private String templateName;

    @NotBlank(message = "Display name is required")
    private String displayName;

    private String configuration;

    private Boolean isDefault;

    private String contentTypeName;

    private List<String> sectionOrder;

    private List<FieldLayout> fieldLayouts;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class FieldLayout {
        private String fieldName;
        private Integer colSpan;
        private Integer rowOrder;
        private Boolean visible;
        private String cssClass;
    }
}
