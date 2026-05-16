-- QualiGEDMaster Metadata Service Database Schema
-- Database: MySQL 8.0

CREATE DATABASE IF NOT EXISTS qualiged_metadata CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE qualiged_metadata;

-- Metadata Models Table
CREATE TABLE IF NOT EXISTS metadata_models (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    technical_name VARCHAR(100) NOT NULL UNIQUE,
    namespace VARCHAR(50) NOT NULL,
    description VARCHAR(500),
    version VARCHAR(20) NOT NULL DEFAULT '1.0',
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    is_system BOOLEAN NOT NULL DEFAULT FALSE,
    parent_model_id BIGINT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by VARCHAR(100) NOT NULL,
    updated_by VARCHAR(100),
    INDEX idx_model_technical_name (technical_name),
    INDEX idx_model_namespace (namespace),
    INDEX idx_model_status (status),
    FOREIGN KEY (parent_model_id) REFERENCES metadata_models(id) ON DELETE SET NULL
);

-- Content Types Table
CREATE TABLE IF NOT EXISTS content_types (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    technical_name VARCHAR(100) NOT NULL UNIQUE,
    display_name VARCHAR(200) NOT NULL,
    description VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    icon VARCHAR(100),
    color VARCHAR(20),
    display_order INT,
    parent_type_id BIGINT,
    model_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by VARCHAR(100) NOT NULL,
    INDEX idx_content_type_name (technical_name),
    INDEX idx_content_type_status (status),
    FOREIGN KEY (parent_type_id) REFERENCES content_types(id) ON DELETE SET NULL,
    FOREIGN KEY (model_id) REFERENCES metadata_models(id) ON DELETE CASCADE
);

-- Metadata Fields Table
CREATE TABLE IF NOT EXISTS metadata_fields (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    field_name VARCHAR(100) NOT NULL,
    label VARCHAR(200) NOT NULL,
    placeholder VARCHAR(200),
    data_type VARCHAR(30) NOT NULL,
    ui_component VARCHAR(30) DEFAULT 'TEXTBOX',
    required BOOLEAN NOT NULL DEFAULT FALSE,
    searchable BOOLEAN NOT NULL DEFAULT TRUE,
    filterable BOOLEAN NOT NULL DEFAULT TRUE,
    sortable BOOLEAN NOT NULL DEFAULT FALSE,
    indexed BOOLEAN NOT NULL DEFAULT TRUE,
    unique_field BOOLEAN NOT NULL DEFAULT FALSE,
    read_only BOOLEAN NOT NULL DEFAULT FALSE,
    hidden BOOLEAN NOT NULL DEFAULT FALSE,
    default_value VARCHAR(500),
    regex VARCHAR(500),
    regex_message VARCHAR(500),
    min_value DOUBLE,
    max_value DOUBLE,
    min_length INT,
    max_length INT,
    display_order INT,
    section VARCHAR(100),
    options TEXT,
    validation_rules TEXT,
    help_text VARCHAR(500),
    tooltip VARCHAR(500),
    parent_field_id BIGINT,
    content_type_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_field_name (field_name),
    INDEX idx_field_content_type (content_type_id),
    INDEX idx_field_section (section),
    FOREIGN KEY (parent_field_id) REFERENCES metadata_fields(id) ON DELETE SET NULL,
    FOREIGN KEY (content_type_id) REFERENCES content_types(id) ON DELETE CASCADE
);

-- Aspects Table
CREATE TABLE IF NOT EXISTS aspects (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    technical_name VARCHAR(100) NOT NULL UNIQUE,
    display_name VARCHAR(200) NOT NULL,
    description VARCHAR(500),
    status VARCHAR(20) NOT NULL DEFAULT 'DRAFT',
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    icon VARCHAR(100),
    color VARCHAR(20),
    model_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    created_by VARCHAR(100) NOT NULL,
    INDEX idx_aspect_name (technical_name),
    INDEX idx_aspect_status (status),
    FOREIGN KEY (model_id) REFERENCES metadata_models(id) ON DELETE CASCADE
);

-- Aspect Fields Table
CREATE TABLE IF NOT EXISTS aspect_fields (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    field_name VARCHAR(100) NOT NULL,
    label VARCHAR(200) NOT NULL,
    placeholder VARCHAR(200),
    data_type VARCHAR(30) NOT NULL,
    ui_component VARCHAR(30) DEFAULT 'TEXTBOX',
    required BOOLEAN NOT NULL DEFAULT FALSE,
    searchable BOOLEAN NOT NULL DEFAULT TRUE,
    filterable BOOLEAN NOT NULL DEFAULT TRUE,
    default_value VARCHAR(500),
    regex VARCHAR(500),
    display_order INT,
    section VARCHAR(100),
    options TEXT,
    aspect_id BIGINT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_aspect_field_name (field_name),
    INDEX idx_aspect_field_aspect (aspect_id),
    FOREIGN KEY (aspect_id) REFERENCES aspects(id) ON DELETE CASCADE
);

-- Content Type Aspects (Join Table)
CREATE TABLE IF NOT EXISTS content_type_aspects (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    content_type_id BIGINT NOT NULL,
    aspect_id BIGINT NOT NULL,
    display_order INT,
    required BOOLEAN NOT NULL DEFAULT FALSE,
    INDEX idx_ct_aspect_content_type (content_type_id),
    INDEX idx_ct_aspect_aspect (aspect_id),
    FOREIGN KEY (content_type_id) REFERENCES content_types(id) ON DELETE CASCADE,
    FOREIGN KEY (aspect_id) REFERENCES aspects(id) ON DELETE CASCADE
);

-- Form Sections Table
CREATE TABLE IF NOT EXISTS form_sections (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    section_name VARCHAR(100) NOT NULL,
    label VARCHAR(200) NOT NULL,
    description VARCHAR(500),
    icon VARCHAR(100),
    display_order INT,
    collapsible BOOLEAN NOT NULL DEFAULT TRUE,
    collapsed BOOLEAN NOT NULL DEFAULT FALSE,
    content_type_id BIGINT NOT NULL,
    INDEX idx_form_section_content_type (content_type_id),
    FOREIGN KEY (content_type_id) REFERENCES content_types(id) ON DELETE CASCADE
);

-- Field Constraints Table
CREATE TABLE IF NOT EXISTS field_constraints (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    constraint_type VARCHAR(30) NOT NULL,
    value VARCHAR(500),
    error_message VARCHAR(500),
    is_active BOOLEAN NOT NULL DEFAULT TRUE,
    field_id BIGINT NOT NULL,
    INDEX idx_constraint_field (field_id),
    FOREIGN KEY (field_id) REFERENCES metadata_fields(id) ON DELETE CASCADE
);

-- Document Metadata Table
CREATE TABLE IF NOT EXISTS document_metadata (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    document_id VARCHAR(255) NOT NULL,
    field_id BIGINT NOT NULL,
    field_name VARCHAR(100) NOT NULL,
    value TEXT,
    value_history TEXT,
    version INT NOT NULL DEFAULT 1,
    is_latest BOOLEAN NOT NULL DEFAULT TRUE,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100) NOT NULL,
    INDEX idx_doc_metadata_document (document_id),
    INDEX idx_doc_metadata_field (field_id),
    INDEX idx_doc_metadata_doc_field (document_id, field_id)
);

-- Form Templates Table
CREATE TABLE IF NOT EXISTS form_templates (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    template_name VARCHAR(100) NOT NULL UNIQUE,
    display_name VARCHAR(200) NOT NULL,
    configuration TEXT,
    is_default BOOLEAN NOT NULL DEFAULT FALSE,
    content_type_id BIGINT,
    created_by VARCHAR(100) NOT NULL,
    INDEX idx_form_template_name (template_name),
    INDEX idx_form_template_content_type (content_type_id),
    FOREIGN KEY (content_type_id) REFERENCES content_types(id) ON DELETE SET NULL
);

-- Categories Table
CREATE TABLE IF NOT EXISTS categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    description VARCHAR(500),
    icon VARCHAR(100),
    color VARCHAR(20),
    display_order INT,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',
    parent_category_id BIGINT,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    INDEX idx_category_name (name),
    INDEX idx_category_parent (parent_category_id),
    FOREIGN KEY (parent_category_id) REFERENCES categories(id) ON DELETE SET NULL
);

-- Tags Table
CREATE TABLE IF NOT EXISTS tags (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL UNIQUE,
    color VARCHAR(7),
    description VARCHAR(500),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    created_by VARCHAR(100),
    INDEX idx_tag_name (name)
);
