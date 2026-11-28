package io.github.raaviarora.documentqa.document.exception;

import io.github.raaviarora.documentqa.document.entity.DocumentStatus;

import java.util.UUID;

public class DocumentNotReadyException extends RuntimeException {

    public DocumentNotReadyException(UUID documentId, DocumentStatus status) {

        super("Document: " + documentId + " is not ready for retrieval. Status: " + status);
    }
}
