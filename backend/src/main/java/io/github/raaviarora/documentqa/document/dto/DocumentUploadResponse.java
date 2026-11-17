package io.github.raaviarora.documentqa.document.dto;

public record DocumentUploadResponse(
        String documentId,
        String fileName,
        int chunkCount,
        int storedChunks,
        String message
) {
}
