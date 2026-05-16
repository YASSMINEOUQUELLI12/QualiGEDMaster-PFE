package com.qualiged.metadata.dto.request;

import com.qualiged.metadata.entity.enums.FieldDataType;
import com.qualiged.metadata.entity.enums.UIComponentType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.List;
import java.util.Map;

/**
 * Request DTO for creating/updating ContentType
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ContentTypeRequest {

    @NotBlank(message = "Technical name is required")
    @Size(max = 100, message = "Technical name must be less than 100 characters")
    private String technicalName;

    @NotBlank(message = "Display name is required")
    @Size(max = 200, message = "Display name must be less than 200 characters")
    private String displayName;

    @Size(max = 500, message = "Description must be less than 500 characters")
    private String description;

    private String status;

    private Boolean isActive;

    private String icon;

    private String color;

    private Integer displayOrder;

    private Long parentTypeId;

    @NotBlank(message = "Model name is required")
    private String modelTechnicalName;

    private List<FieldRequest> fields;

    private List<String> aspectNames;

    private List<SectionRequest> sections;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class FieldRequest {
        private String fieldName;
        private String label;
        private String placeholder;
        private FieldDataType dataType;
        private UIComponentType uiComponent;
        private Boolean required;
        private Boolean searchable;
        private Boolean filterable;
        private Boolean sortable;
        private Boolean indexed;
        private Boolean unique;
        private Boolean readOnly;
        private Boolean hidden;
        private String defaultValue;
        private String regex;
        private String regexMessage;
        private Double minValue;
        private Double maxValue;
        private Integer minLength;
        private Integer maxLength;
        private Integer displayOrder;
        private String section;
        private List<Map<String, String>> options;
        private Map<String, Object> validationRules;
        private String helpText;
        private String tooltip;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SectionRequest {
        private String sectionName;
        private String label;
        private String description;
        private String icon;
        private Integer displayOrder;
        private Boolean collapsible;
        private Boolean collapsed;
    }
}
