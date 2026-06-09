package com.qualiged.document.config;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

/**
 * Unifie les données entre l'ancienne base Docker {@code document-service-db}
 * et la base canonique {@code qualiged_document}, puis normalise owner_id / user_id.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class DocumentLegacyDatabaseMigrator {

    private static final String LEGACY_DB = "document-service-db";

    private final JdbcTemplate jdbc;

    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        migrateFromLegacyDatabase();
        normalizeOwnerIds();
        ensureFullTextIndex();
    }

    private void migrateFromLegacyDatabase() {
        if (!schemaExists(LEGACY_DB) || !tableExists(LEGACY_DB, "documents")) {
            return;
        }
        long legacyCount = countIn(LEGACY_DB, "documents");
        if (legacyCount == 0) {
            return;
        }
        long currentCount = countInCurrent("documents");
        if (currentCount > 0) {
            log.info("Migration ignorée : la base courante contient déjà {} document(s).", currentCount);
            return;
        }
        log.info("Migration de {} document(s) depuis `{}` vers la base courante…", legacyCount, LEGACY_DB);
        jdbc.update("""
                INSERT INTO documents (
                    id, author, contenu, conversion_target_format, current_file_name, current_stored_path,
                    current_version, date_creation, deleted, description, user_id, source_document_id,
                    statut, title, type, owner_id, validation_comment, validation_date
                )
                SELECT
                    id, author, contenu, conversion_target_format, current_file_name, current_stored_path,
                    current_version, date_creation, deleted, description, user_id, source_document_id,
                    statut, title, type, owner_id, validation_comment, validation_date
                FROM `%s`.documents
                """.formatted(LEGACY_DB));
        if (tableExists(LEGACY_DB, "document_versions") && tableExistsCurrent("document_versions")) {
            jdbc.update("""
                    INSERT INTO document_versions (
                        id, author, conversion_target_format, created_at, derived_from_version_number,
                        file_name, date_creation, status, title, type, stored_path, uploaded_at,
                        version_number, version_origin, document_id
                    )
                    SELECT
                        id, author, conversion_target_format, created_at, derived_from_version_number,
                        file_name, date_creation, status, title, type, stored_path, uploaded_at,
                        version_number, version_origin, document_id
                    FROM `%s`.document_versions
                    """.formatted(LEGACY_DB));
        }
        log.info("Migration legacy terminée.");
    }

    private void normalizeOwnerIds() {
        if (!tableExistsCurrent("documents")) {
            return;
        }
        int synced = jdbc.update("""
                UPDATE documents
                SET owner_id = user_id
                WHERE user_id IS NOT NULL
                  AND (owner_id IS NULL OR owner_id = 0 OR owner_id <> user_id)
                """);
        int defaulted = jdbc.update("""
                UPDATE documents
                SET owner_id = COALESCE(user_id, 1),
                    user_id = COALESCE(user_id, 1)
                WHERE owner_id IS NULL
                """);
        if (synced > 0 || defaulted > 0) {
            log.info("owner_id normalisé (sync={}, default={}).", synced, defaulted);
        }
    }

    private void ensureFullTextIndex() {
        if (!tableExistsCurrent("documents")) {
            return;
        }
        try {
            jdbc.execute("""
                    CREATE FULLTEXT INDEX idx_documents_fulltext
                    ON documents (title, description, contenu)
                    """);
            log.info("Index FULLTEXT idx_documents_fulltext créé.");
        } catch (DataAccessException ex) {
            String msg = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : ex.getMessage();
            if (msg != null && (msg.contains("Duplicate key name") || msg.contains("already exists"))) {
                return;
            }
            log.warn("Index FULLTEXT non créé (recherche LIKE de secours) : {}", msg);
        }
    }

    private boolean schemaExists(String schema) {
        Integer count = jdbc.queryForObject(
                "SELECT COUNT(*) FROM information_schema.SCHEMATA WHERE SCHEMA_NAME = ?",
                Integer.class,
                schema
        );
        return count != null && count > 0;
    }

    private boolean tableExists(String schema, String table) {
        Integer count = jdbc.queryForObject(
                """
                        SELECT COUNT(*) FROM information_schema.TABLES
                        WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?
                        """,
                Integer.class,
                schema,
                table
        );
        return count != null && count > 0;
    }

    private boolean tableExistsCurrent(String table) {
        Integer count = jdbc.queryForObject(
                """
                        SELECT COUNT(*) FROM information_schema.TABLES
                        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?
                        """,
                Integer.class,
                table
        );
        return count != null && count > 0;
    }

    private long countIn(String schema, String table) {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM `" + schema + "`." + table, Long.class);
        return count == null ? 0L : count;
    }

    private long countInCurrent(String table) {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM " + table, Long.class);
        return count == null ? 0L : count;
    }
}
