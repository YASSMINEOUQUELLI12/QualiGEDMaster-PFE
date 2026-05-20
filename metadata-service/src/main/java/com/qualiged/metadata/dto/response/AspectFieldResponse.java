package com.qualiged.metadata.dto.response;

import com.qualiged.metadata.entity.enums.FieldDataType;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Response DTO for AspectField
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AspectFieldResponse {

    private Long id;
    private String fieldName;
    private String label;
    private String placeholder;
    private FieldDataType dataType;
    private String dataTypeLabel;
    private Boolean required;
    private Boolean searchable;
    private Boolean filterable;
    private String defaultValue;
    private String regex;
    private Integer displayOrder;
    private String section;
    private List<String> options;
    private LocalDateTime createdAt;
}
