package com.qualiged.metadata.modelsmanager.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MmDocumentTypeRequest {

    @NotBlank @Size(max = 255) private String name;
    @NotBlank @Size(max = 128)
    @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9_-]*$")
    private String code;
    private Long parentTypeId;
    @Size(max = 2000) private String description;
    private Boolean creatable;
    private Boolean archiveable;
    private Boolean versionable;
}
