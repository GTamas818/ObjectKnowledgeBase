CREATE TABLE ml_model (
    id BIGSERIAL PRIMARY KEY,

    name VARCHAR(100) NOT NULL,
    version VARCHAR(50) NOT NULL,

    description TEXT,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT uk_ml_model_name_version
    UNIQUE (name, version)
);

CREATE TABLE knowledge_object (
    id BIGSERIAL PRIMARY KEY,

    ml_model_id BIGINT NOT NULL,

    ml_label VARCHAR(255) NOT NULL,

    display_name VARCHAR(255) NOT NULL,

    description TEXT,

    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    updated_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_knowledge_object_model
        FOREIGN KEY (ml_model_id)
        REFERENCES ml_model(id)
        ON DELETE RESTRICT,

    CONSTRAINT uk_model_label
        UNIQUE (ml_model_id, ml_label)
);

CREATE TABLE document (
    id BIGSERIAL PRIMARY KEY,

    knowledge_object_id BIGINT NOT NULL,

    original_file_name VARCHAR(255) NOT NULL,

    stored_file_name VARCHAR(255) NOT NULL,

    content_type VARCHAR(100) NOT NULL,

    file_size BIGINT NOT NULL,

    uploaded_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,

    CONSTRAINT fk_document_object
        FOREIGN KEY (knowledge_object_id)
        REFERENCES knowledge_object(id)
        ON DELETE CASCADE
);

CREATE INDEX idx_knowledge_object_model
    ON knowledge_object(ml_model_id);

CREATE INDEX idx_document_object
    ON document(knowledge_object_id);