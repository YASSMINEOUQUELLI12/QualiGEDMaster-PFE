package com.qualiged.metadata.modelsmanager.dto;

import com.qualiged.metadata.modelsmanager.domain.MmPropertyOwnerType;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MmPropertyResponse {
    private Long id;
    private MmPropertyOwnerType ownerType;
    private Long ownerId;
    private String name;
    private String code;
    private String dataType;
    private Boolean required;
    private Boolean searchable;
    private Boolean indexed;
    private Boolean multiple;
    private Boolean uniqueField;
    private String defaultValue;
    private Integer displayOrder;
    private String uiHint;
    private Boolean inherited;
}
