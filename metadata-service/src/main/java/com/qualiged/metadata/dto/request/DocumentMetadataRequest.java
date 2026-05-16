package com.qualiged.metadata.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

import java.util.List;
import java.util.Map;

/**
 * Request DTO for document metadata
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentMetadataRequest {

    @NotBlank(message = "Document ID is required")
    private String documentId;

    private String contentTypeName;

    private Map<String, Object> metadataValues;

    private List<MetadataValue> values;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MetadataValue {
        private Long fieldId;
        private String fieldName;
        private String value;
    }
}
