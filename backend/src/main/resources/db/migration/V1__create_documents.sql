CREATE TABLE documents (
    id UUID NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    file_size BIGINT NOT NULL,
    status VARCHAR(30) NOT NULL,
    chunk_count INTEGER NOT NULL,
    stored_chunks INTEGER NOT NULL,
    failure_reason VARCHAR(500),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT documents_pkey
       PRIMARY KEY (id),

    CONSTRAINT documents_status_check
       CHECK (
           status IN (
                  'UPLOADED',
                  'PROCESSING',
                  'COMPLETED',
                  'FAILED',
                  'DELETING'
               )
           )
);