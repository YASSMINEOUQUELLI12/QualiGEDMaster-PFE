package com.qualiged.metadata.modelsmanager.dto;

import com.qualiged.metadata.modelsmanager.domain.MmAssociationType;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MmAssociationRequest {
    @NotNull private Long sourceTypeId;
    @NotNull private Long targetTypeId;
    @NotNull private MmAssociationType associationType;
}
