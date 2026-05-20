package com.qualiged.metadata.dto.request;

import com.qualiged.metadata.entity.enums.FieldDataType;
import com.qualiged.metadata.entity.enums.UIComponentType;
import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.util.List;
import java.util.Map;

/**
 * Request DTO for creating/updating MetadataField
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MetadataFieldRequest {

    @NotBlank(message = "Field name is required")
    private String fieldName;

    @NotBlank(message = "Label is required")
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

    private Long contentTypeId;

    private Long parentFieldId;
}
