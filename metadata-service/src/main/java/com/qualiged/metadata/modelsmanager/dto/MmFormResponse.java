package com.qualiged.metadata.modelsmanager.dto;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MmFormResponse {
    private Long id;
    private Long typeId;
    private String jsonConfig;
}
