package com.qualiged.metadata.modelsmanager.dto;

import com.qualiged.metadata.modelsmanager.domain.MmConstraintType;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MmConstraintResponse {
    private Long id;
    private Long propertyId;
    private MmConstraintType constraintType;
    private String valuesJson;
    private String regexPattern;
    private Double minValue;
    private Double maxValue;
    private String errorMessage;
}
