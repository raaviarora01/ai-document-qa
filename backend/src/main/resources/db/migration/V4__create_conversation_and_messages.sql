CREATE TABLE conversations (
    id UUID NOT NULL,
    document_id UUID NOT NULL,
    title VARCHAR(200) NOT NULL,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    updated_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT conversations_pkey PRIMARY KEY (id),

    CONSTRAINT conversations_document_fk
        FOREIGN KEY (document_id)
        REFERENCES documents(id)
        ON DELETE CASCADE
);

CREATE TABLE messages (
    id UUID NOT NULL,
    conversation_id UUID NOT NULL,
    role VARCHAR(20) NOT NULL,
    content TEXT NOT NULL,
    sources JSONB NOT NULL DEFAULT '[]'::jsonb,
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,

    CONSTRAINT messages_pkey PRIMARY KEY (id),

    CONSTRAINT messages_conversation_fk
        FOREIGN KEY (conversation_id)
        REFERENCES conversations(id)
        ON DELETE CASCADE,

    CONSTRAINT messages_role_check
        CHECK (role IN ('USER', 'ASSISTANT'))
);

CREATE INDEX idx_conversations_document_updated
    ON conversations(document_id, updated_at DESC, id ASC);

CREATE INDEX idx_messages_conversation_created
    ON messages(conversation_id, created_at ASC, id ASC);