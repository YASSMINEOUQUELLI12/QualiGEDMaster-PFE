package com.qualiged.metadata.modelsmanager.dto;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MmAspectResponse {
    private Long id;
    private Long modelId;
    private String name;
    private String code;
    private String description;
}
