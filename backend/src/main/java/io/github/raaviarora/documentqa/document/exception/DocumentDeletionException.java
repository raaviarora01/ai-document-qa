package io.github.raaviarora.documentqa.document.exception;

import java.util.UUID;

public class DocumentDeletionException extends RuntimeException {
    public DocumentDeletionException(UUID documentId, Throwable cause) {
        super("Failed to delete document: " + documentId, cause);
    }
}
