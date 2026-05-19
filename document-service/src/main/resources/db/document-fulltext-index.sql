-- =============================================================================
-- QualiGED — index FULLTEXT sur documents (title, description, contenu)
-- À exécuter dans la MÊME base que spring.datasource.url (qualiged_document)
-- =============================================================================

-- 1) Sélectionner la base (adapte le nom si différent dans application.yml)
USE `qualiged_document`;

-- 2) Vérifier le moteur (FULLTEXT InnoDB OK depuis MySQL 5.6+ / MariaDB 10.0+)
--    SELECT ENGINE FROM information_schema.TABLES
--    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'documents';

-- 3) Colonnes pour la recherche (ignorer l’erreur "Duplicate column" si déjà créées par Hibernate)
ALTER TABLE documents ADD COLUMN description TEXT NULL;
ALTER TABLE documents ADD COLUMN contenu LONGTEXT NULL;

-- 4) Supprimer l’ancien index si tu relances le script (erreur OK si l’index n’existait pas)
--    MySQL 8+ / MariaDB : décommente si besoin
-- DROP INDEX idx_documents_fulltext ON documents;

-- 5) Créer l’index FULLTEXT (erreur "Duplicate key name" = déjà fait, rien à refaire)
CREATE FULLTEXT INDEX idx_documents_fulltext ON documents (title, description, contenu);

-- 6) Vérification
-- SHOW INDEX FROM documents WHERE Key_name = 'idx_documents_fulltext';
