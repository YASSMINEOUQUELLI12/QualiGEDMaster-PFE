package com.qualiged.metadata.dto.response;

import lombok.*;

import java.util.List;
import java.util.Map;

/**
 * Response DTO for Dynamic Form generation
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DynamicFormResponse {

    private String contentTypeName;
    private String displayName;
    private List<FormSectionResponse> sections;
    private List<DynamicFieldResponse> fields;
    private Map<String, Object> validationRules;
    private String submitEndpoint;
    private String updateEndpoint;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class DynamicFieldResponse {
        private String fieldName;
        private String label;
        private String placeholder;
        private String dataType;
        private String uiComponent;
        private Boolean required;
        private String section;
        private Integer displayOrder;
        private List<Map<String, String>> options;
        private String defaultValue;
        private String regex;
        private String regexMessage;
        private Double minValue;
        private Double maxValue;
        private Integer minLength;
        private Integer maxLength;
        private String helpText;
        private String tooltip;
        private Boolean readOnly;
        private Boolean hidden;
    }
}
