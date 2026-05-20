-- Models Manager schema (QualiGED Admin Tools parity). Prefix mm_ avoids clashes with legacy metadata tables.
-- MySQL 8+. For PostgreSQL see metadata-service/sql/models-manager/postgresql/V202605141900__models_manager.sql

CREATE TABLE IF NOT EXISTS mm_models (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(255) NOT NULL,
    code VARCHAR(128) NOT NULL UNIQUE,
    namespace VARCHAR(128) NOT NULL,
    description VARCHAR(2000),
    version VARCHAR(64) NOT NULL DEFAULT '1.0',
    status VARCHAR(32) NOT NULL DEFAULT 'DRAFT',
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    INDEX idx_mm_models_active (active),
    INDEX idx_mm_models_status (status)
);

CREATE TABLE IF NOT EXISTS mm_document_types (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    model_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    code VARCHAR(128) NOT NULL,
    parent_type_id BIGINT,
    description VARCHAR(2000),
    creatable BOOLEAN NOT NULL DEFAULT TRUE,
    archiveable BOOLEAN NOT NULL DEFAULT TRUE,
    versionable BOOLEAN NOT NULL DEFAULT TRUE,
    UNIQUE KEY uk_mm_document_types_model_code (model_id, code),
    CONSTRAINT fk_mm_dt_model FOREIGN KEY (model_id) REFERENCES mm_models(id) ON DELETE CASCADE,
    CONSTRAINT fk_mm_dt_parent FOREIGN KEY (parent_type_id) REFERENCES mm_document_types(id) ON DELETE SET NULL
);

CREATE TABLE IF NOT EXISTS mm_aspects (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    model_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    code VARCHAR(128) NOT NULL,
    description VARCHAR(2000),
    UNIQUE KEY uk_mm_aspects_model_code (model_id, code),
    CONSTRAINT fk_mm_aspect_model FOREIGN KEY (model_id) REFERENCES mm_models(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS mm_properties (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    owner_type VARCHAR(32) NOT NULL,
    owner_id BIGINT NOT NULL,
    name VARCHAR(255) NOT NULL,
    code VARCHAR(128) NOT NULL,
    data_type VARCHAR(64) NOT NULL,
    required BOOLEAN NOT NULL DEFAULT FALSE,
    searchable BOOLEAN NOT NULL DEFAULT TRUE,
    indexed BOOLEAN NOT NULL DEFAULT TRUE,
    multiple BOOLEAN NOT NULL DEFAULT FALSE,
    unique_field BOOLEAN NOT NULL DEFAULT FALSE,
    default_value VARCHAR(2000),
    display_order INT DEFAULT 0,
    ui_hint VARCHAR(64),
    UNIQUE KEY uk_mm_props_owner_code (owner_type, owner_id, code),
    INDEX idx_mm_props_owner (owner_type, owner_id)
);

CREATE TABLE IF NOT EXISTS mm_constraints (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    property_id BIGINT NOT NULL,
    constraint_type VARCHAR(32) NOT NULL,
    values_json TEXT,
    regex_pattern VARCHAR(2000),
    min_value DOUBLE,
    max_value DOUBLE,
    error_message VARCHAR(1000),
    CONSTRAINT fk_mm_constraint_prop FOREIGN KEY (property_id) REFERENCES mm_properties(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS mm_forms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    type_id BIGINT NOT NULL,
    json_config LONGTEXT NOT NULL,
    CONSTRAINT fk_mm_form_type FOREIGN KEY (type_id) REFERENCES mm_document_types(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS mm_associations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    source_type_id BIGINT NOT NULL,
    target_type_id BIGINT NOT NULL,
    association_type VARCHAR(32) NOT NULL,
    CONSTRAINT fk_mm_assoc_src FOREIGN KEY (source_type_id) REFERENCES mm_document_types(id) ON DELETE CASCADE,
    CONSTRAINT fk_mm_assoc_tgt FOREIGN KEY (target_type_id) REFERENCES mm_document_types(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS mm_mandatory_aspects (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    type_id BIGINT NOT NULL,
    aspect_id BIGINT NOT NULL,
    display_order INT DEFAULT 0,
    UNIQUE KEY uk_mm_mandatory_unique (type_id, aspect_id),
    CONSTRAINT fk_mm_mand_type FOREIGN KEY (type_id) REFERENCES mm_document_types(id) ON DELETE CASCADE,
    CONSTRAINT fk_mm_mand_aspect FOREIGN KEY (aspect_id) REFERENCES mm_aspects(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS mm_model_versions (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    model_id BIGINT NOT NULL,
    version VARCHAR(128) NOT NULL,
    exported_json LONGTEXT NOT NULL,
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    CONSTRAINT fk_mm_mv_model FOREIGN KEY (model_id) REFERENCES mm_models(id) ON DELETE CASCADE,
    INDEX idx_mm_mv_model (model_id)
);
