package com.qualiged.document.repository;

import com.qualiged.document.entity.Document;
import org.springframework.data.domain.Page;

import java.util.Collections;
import java.util.Map;

/**
 * Search page with optional per-row FULLTEXT relevance (MySQL MATCH score).
 */
public record DocumentSearchPage(Page<Document> page, Map<Long, Double> relevanceByDocumentId) {

    public DocumentSearchPage {
        relevanceByDocumentId = relevanceByDocumentId == null
                ? Collections.emptyMap()
                : Map.copyOf(relevanceByDocumentId);
    }
}
