package com.qualiged.metadata.modelsmanager.dto;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MmMandatoryAspectResponse {
    private Long id;
    private Long typeId;
    private Long aspectId;
    private Integer displayOrder;
}
