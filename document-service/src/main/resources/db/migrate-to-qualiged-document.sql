-- Migration manuelle : document-service-db → qualiged_document
-- Exécuter sur MySQL Docker (port 3307) si la migration auto au démarrage n'a pas suffi.
--   docker exec -i qualigedmaster-plateforme-project-1-mysql-1 mysql -uroot -proot < document-service/src/main/resources/db/migrate-to-qualiged-document.sql

USE qualiged_document;

INSERT INTO documents (
    id, author, contenu, conversion_target_format, current_file_name, current_stored_path,
    current_version, date_creation, deleted, description, user_id, source_document_id,
    statut, title, type, owner_id, validation_comment, validation_date
)
SELECT
    d.id, d.author, d.contenu, d.conversion_target_format, d.current_file_name, d.current_stored_path,
    d.current_version, d.date_creation, d.deleted, d.description, d.user_id, d.source_document_id,
    d.statut, d.title, d.type, d.owner_id, d.validation_comment, d.validation_date
FROM `document-service-db`.documents d
WHERE NOT EXISTS (SELECT 1 FROM documents t WHERE t.id = d.id);

INSERT INTO document_versions (
    id, author, conversion_target_format, created_at, derived_from_version_number,
    file_name, date_creation, status, title, type, stored_path, uploaded_at,
    version_number, version_origin, document_id
)
SELECT
    v.id, v.author, v.conversion_target_format, v.created_at, v.derived_from_version_number,
    v.file_name, v.date_creation, v.status, v.title, v.type, v.stored_path, v.uploaded_at,
    v.version_number, v.version_origin, v.document_id
FROM `document-service-db`.document_versions v
WHERE NOT EXISTS (SELECT 1 FROM document_versions t WHERE t.id = v.id);

UPDATE documents
SET owner_id = user_id
WHERE user_id IS NOT NULL AND (owner_id IS NULL OR owner_id <> user_id);

UPDATE documents
SET owner_id = COALESCE(user_id, 1), user_id = COALESCE(user_id, 1)
WHERE owner_id IS NULL;

CREATE FULLTEXT INDEX idx_documents_fulltext ON documents (title, description, contenu);
