-- Métadonnées d'historique par version (conversion, remplacement, etc.)
ALTER TABLE document_versions
    ADD COLUMN IF NOT EXISTS version_origin VARCHAR(32) NULL,
    ADD COLUMN IF NOT EXISTS conversion_target_format VARCHAR(32) NULL,
    ADD COLUMN IF NOT EXISTS derived_from_version_number INT NULL;

CREATE INDEX IF NOT EXISTS idx_document_versions_origin ON document_versions (version_origin);
