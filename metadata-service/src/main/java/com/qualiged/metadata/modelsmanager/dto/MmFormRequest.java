package com.qualiged.metadata.modelsmanager.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MmFormRequest {
    @NotNull private Long typeId;
    @NotBlank private String jsonConfig;
}
