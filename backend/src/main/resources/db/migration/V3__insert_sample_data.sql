-- ===========================================
-- Sample ML Model
-- ===========================================

INSERT INTO ml_model (
    name,
    version,
    description,
    created_at
)
VALUES (
           'YOLOv8',
           '8.0',
           'YOLOv8 sample model',
           CURRENT_TIMESTAMP
       );

-- ===========================================
-- Sample Knowledge Object
-- ===========================================

INSERT INTO knowledge_object (
    ml_model_id,
    ml_label,
    display_name,
    description,
    created_at,
    updated_at
)
VALUES (
           (
               SELECT id
               FROM ml_model
               WHERE name = 'YOLOv8'
                 AND version = '8.0'
           ),
           'coffee_mug',
           'Kávésbögre',
           'Fehér porcelán kávésbögre.',
           CURRENT_TIMESTAMP,
           CURRENT_TIMESTAMP
       );

-- ===========================================
-- Sample Document
-- ===========================================

INSERT INTO document (
    knowledge_object_id,
    original_file_name,
    stored_file_name,
    content_type,
    file_size,
    uploaded_at
)
VALUES (
           (
               SELECT id
               FROM knowledge_object
               WHERE ml_label = 'coffee_mug'
           ),
           'hasznalati_utmutato.pdf',
           'sample_manual.pdf',
           'application/pdf',
           245678,
           CURRENT_TIMESTAMP
       );