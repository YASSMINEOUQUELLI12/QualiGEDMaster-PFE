package com.qualiged.metadata.modelsmanager.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MmAspectRequest {
    @NotBlank @Size(max = 255) private String name;
    @NotBlank @Size(max = 128) @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9_-]*$") private String code;
    @Size(max = 2000) private String description;
}
