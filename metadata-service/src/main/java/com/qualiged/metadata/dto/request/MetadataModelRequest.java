package com.qualiged.metadata.dto.request;

import com.qualiged.metadata.entity.enums.Status;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

import java.util.List;

/**
 * Request DTO for creating/updating MetadataModel
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MetadataModelRequest {

    @NotBlank(message = "Technical name is required")
    @Size(max = 100, message = "Technical name must be less than 100 characters")
    private String technicalName;

    @NotBlank(message = "Namespace is required")
    @Size(max = 50, message = "Namespace must be less than 50 characters")
    private String namespace;

    @Size(max = 500, message = "Description must be less than 500 characters")
    private String description;

    private String version;

    private Status status;

    private Boolean isActive;

    private Long parentModelId;

    private List<String> contentTypeNames;

    private List<String> aspectNames;
}
