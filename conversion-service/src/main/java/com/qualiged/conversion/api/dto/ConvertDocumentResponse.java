package com.qualiged.conversion.api.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ConvertDocumentResponse {

    private boolean success;
    private String outputPath;
    private String message;

    /**
     * Machine-readable code for integrators ({@code VALIDATION_ERROR}, {@code UNSUPPORTED}, …).
     */
    private String errorCode;

    public static ConvertDocumentResponse ok(String outputPath, String message) {
        return ConvertDocumentResponse.builder()
                .success(true)
                .outputPath(outputPath)
                .message(message)
                .build();
    }

    public static ConvertDocumentResponse failure(String message, String errorCode) {
        return ConvertDocumentResponse.builder()
                .success(false)
                .outputPath(null)
                .message(message)
                .errorCode(errorCode)
                .build();
    }
}
