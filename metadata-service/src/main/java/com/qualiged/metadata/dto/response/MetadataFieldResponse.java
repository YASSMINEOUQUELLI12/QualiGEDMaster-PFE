package com.qualiged.metadata.dto.response;

import com.qualiged.metadata.entity.enums.FieldDataType;
import com.qualiged.metadata.entity.enums.UIComponentType;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Response DTO for MetadataField
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MetadataFieldResponse {

    private Long id;
    private String fieldName;
    private String label;
    private String placeholder;
    private FieldDataType dataType;
    private String dataTypeLabel;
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
    private Long contentTypeId;
    private String contentTypeName;
    private Long parentFieldId;
    private List<ConstraintResponse> constraints;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
