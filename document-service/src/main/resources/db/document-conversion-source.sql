-- Référence document source après conversion (Hibernate ddl-auto=update peut aussi créer les colonnes).
ALTER TABLE documents
    ADD COLUMN IF NOT EXISTS source_document_id BIGINT NULL,
    ADD COLUMN IF NOT EXISTS conversion_target_format VARCHAR(16) NULL;

CREATE INDEX IF NOT EXISTS idx_documents_source_document_id ON documents (source_document_id);
