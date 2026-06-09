package com.qualiged.document.repository;

import com.qualiged.document.entity.DocumentStatus;
import org.springframework.data.domain.Pageable;

import java.time.LocalDateTime;

public interface DocumentRepositoryCustom {

    /**
     * @param searchText free text (API still uses {@code title} query param); searched across title, description, contenu
     */
    DocumentSearchPage searchAccessible(
            Long userId,
            String searchText,
            String type,
            String author,
            DocumentStatus status,
            LocalDateTime fromDate,
            LocalDateTime toDate,
            boolean deleted,
            Pageable pageable
    );

    /** Liste globale (rôle ADMIN) — tous les documents de la plateforme. */
    DocumentSearchPage searchAll(
            String searchText,
            String type,
            String author,
            DocumentStatus status,
            LocalDateTime fromDate,
            LocalDateTime toDate,
            boolean deleted,
            Pageable pageable
    );
}
