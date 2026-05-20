package com.qualiged.metadata.modelsmanager.dto;

import com.qualiged.metadata.modelsmanager.domain.MmConstraintType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MmConstraintRequest {
    @NotNull private Long propertyId;
    @NotNull private MmConstraintType constraintType;
    private String valuesJson;
    private String regexPattern;
    private Double minValue;
    private Double maxValue;
    @Size(max = 1000) private String errorMessage;
}
