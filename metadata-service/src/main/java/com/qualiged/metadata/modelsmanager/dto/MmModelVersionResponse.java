package com.qualiged.metadata.modelsmanager.dto;

import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MmModelVersionResponse {
    private Long id;
    private Long modelId;
    private String version;
    private String exportedJson;
    private java.time.LocalDateTime createdAt;
}
