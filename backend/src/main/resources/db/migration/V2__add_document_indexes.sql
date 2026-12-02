CREATE INDEX idx_documents_created_at_id
    ON documents (
              created_at DESC,
              id ASC
        );

CREATE INDEX idx_documents_status_created_at_id
    ON documents (
              status,
              created_at DESC,
              id ASC
        );