ALTER TABLE documents

    ADD CONSTRAINT documents_file_size_positive
        CHECK (file_size > 0),

ADD CONSTRAINT documents_chunk_count_nonnegative
CHECK (chunk_count >= 0),

ADD CONSTRAINT documents_stored_chunks_valid
CHECK (
    stored_chunks >= 0
    AND stored_chunks <= chunk_count
),

ADD CONSTRAINT documents_completed_chunks_valid
CHECK (
    status <> 'COMPLETED'
    OR (
        chunk_count > 0
        AND stored_chunks = chunk_count
    )
);