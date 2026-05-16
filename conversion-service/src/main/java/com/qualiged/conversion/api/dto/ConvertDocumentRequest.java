package com.qualiged.conversion.api.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ConvertDocumentRequest {

    @NotBlank(message = "sourcePath est obligatoire")
    private String sourcePath;

    /**
     * Logical target format (e.g. {@code PDF}). Currently supported: DOCX → PDF.
     */
    @NotBlank(message = "targetFormat est obligatoire")
    private String targetFormat;
}
