package com.qualiged.metadata.dto.response;

import lombok.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Response DTO for DocumentMetadata
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class DocumentMetadataResponse {

    private Long id;
    private String documentId;
    private String contentTypeName;
    private Map<String, Object> metadataValues;
    private List<MetadataValueResponse> values;
    private LocalDateTime createdAt;
    private String createdBy;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class MetadataValueResponse {
        private Long fieldId;
        private String fieldName;
        private String label;
        private String dataType;
        private String value;
        private String previousValue;
    }
}
