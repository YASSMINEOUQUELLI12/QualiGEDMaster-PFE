package com.qualiged.metadata.modelsmanager.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import com.qualiged.metadata.modelsmanager.domain.MmModelStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.*;

@JsonIgnoreProperties(ignoreUnknown = true)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MmModelRequest {

    @NotBlank @Size(max = 255) private String name;

    /** Unique model code / technical id (ASCII) */
    @NotBlank @Size(max = 128)
    @Pattern(regexp = "^[a-zA-Z][a-zA-Z0-9_-]*$", message = "code must start with letter and contain only alphanumeric, _ -")
    private String code;

    @NotBlank @Size(max = 128) private String namespace;
    @Size(max = 2000) private String description;
    private String version;
    private MmModelStatus status;
    private Boolean active;
}
