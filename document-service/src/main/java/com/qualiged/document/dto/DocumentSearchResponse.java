package com.qualiged.document.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class DocumentSearchResponse {
    private List<DocumentResponse> items;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;
}
