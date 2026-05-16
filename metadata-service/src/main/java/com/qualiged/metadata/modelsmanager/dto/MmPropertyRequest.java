package com.qualiged.metadata.modelsmanager.dto;

import com.qualiged.metadata.modelsmanager.domain.MmPropertyOwnerType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class MmPropertyRequest {

    @NotNull private MmPropertyOwnerType ownerType;
    @NotNull private Long ownerId;

    @NotBlank @Size(max = 255) private String name;
    @NotBlank @Size(max = 128) @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9_-]*$") private String code;
    @NotBlank @Size(max = 64) private String dataType;

    private Boolean required;
    private Boolean searchable;
    private Boolean indexed;
    private Boolean multiple;
    private Boolean uniqueField;
    @Size(max = 2000) private String defaultValue;
    private Integer displayOrder;
    @Size(max = 64) private String uiHint;
}
