package io.github.raaviarora.documentqa.document.dto;

import io.github.raaviarora.documentqa.document.entity.DocumentStatus;

import java.time.Instant;
import java.util.UUID;

public record DocumentResponse (
        UUID documentId,
        String fileName,
        String contentType,
        long fileSize,
        DocumentStatus status,
        int chunkCount,
        int storedChunks,
        String failureReason,
        Instant createdAt,
        Instant updatedAt
){}
