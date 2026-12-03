package io.github.raaviarora.documentqa.message.dto;

import io.github.raaviarora.documentqa.message.MessageRole;
import io.github.raaviarora.documentqa.qa.dto.SourceReference;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record MessageResponse(
        UUID id,
        UUID conversationId,
        MessageRole role,
        String content,
        List<SourceReference> sources,
        Instant createdAt
) {
}
