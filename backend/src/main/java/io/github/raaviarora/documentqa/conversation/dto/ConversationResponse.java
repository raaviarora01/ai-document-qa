package io.github.raaviarora.documentqa.conversation.dto;

import java.time.Instant;
import java.util.UUID;

public record ConversationResponse(
        UUID id,
        UUID documentId,
        String title,
        Instant createdAt,
        Instant updatedAt
) {
}
