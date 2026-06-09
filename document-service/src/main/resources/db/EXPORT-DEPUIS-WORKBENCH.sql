-- =============================================================================
-- ÉTAPE 1 — Exécuter dans MySQL Workbench (votre connexion avec les 6 docs)
-- =============================================================================

-- Quelle base est active ?
SELECT DATABASE();

-- Base active = document_db (double-cliquez sur document_db dans SCHEMAS)
USE document_db;

SELECT COUNT(*) AS nb_documents FROM documents;

-- Vérifier les colonnes propriétaire (important pour l’API)
SELECT id, title, owner_id, user_id, deleted, source_document_id
FROM documents;

-- =============================================================================
-- ÉTAPE 2 — Export via Workbench (menu)
--   Server → Data Export
--   Sélectionner : document_db
--   Cocher : documents (+ document_versions si la table existe)
--   Export to Self-Contained File → documents-export.sql
-- =============================================================================
