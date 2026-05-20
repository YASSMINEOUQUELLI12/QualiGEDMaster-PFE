package com.qualiged.metadata.modelsmanager.dto;

import com.qualiged.metadata.modelsmanager.domain.MmModelStatus;
import lombok.*;

import java.time.LocalDateTime;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MmModelResponse {
    private Long id;
    private String name;
    private String code;
    private String namespace;
    private String description;
    private String version;
    private MmModelStatus status;
    private Boolean active;
    private LocalDateTime createdAt;
}
