package com.qualiged.metadata.modelsmanager.dto;

import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MmMandatoryAspectRequest {
    @NotNull private Long typeId;
    @NotNull private Long aspectId;
    private Integer displayOrder;
}
