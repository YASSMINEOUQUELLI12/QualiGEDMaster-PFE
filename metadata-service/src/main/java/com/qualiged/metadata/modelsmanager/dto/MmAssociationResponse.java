package com.qualiged.metadata.modelsmanager.dto;

import com.qualiged.metadata.modelsmanager.domain.MmAssociationType;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MmAssociationResponse {
    private Long id;
    private Long sourceTypeId;
    private Long targetTypeId;
    private MmAssociationType associationType;
}
