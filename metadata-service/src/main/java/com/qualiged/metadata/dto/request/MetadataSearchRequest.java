package com.qualiged.metadata.dto.request;

import lombok.*;

import java.util.List;

/**
 * Request DTO for searching metadata
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MetadataSearchRequest {

    private String documentId;

    private String contentTypeName;

    private List<String> fields;

    private String query;

    private List<SearchFilter> filters;

    private List<SearchSort> sorts;

    private Integer page;

    private Integer size;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SearchFilter {
        private String fieldName;
        private String operator; // EQ, NE, GT, GTE, LT, LTE, LIKE, IN
        private Object value;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class SearchSort {
        private String fieldName;
        private String direction; // ASC, DESC
    }
}
