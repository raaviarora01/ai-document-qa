package io.github.raaviarora.documentqa.qa.dto;

import java.util.List;
import java.util.UUID;

public record AnswerResponse(
        UUID documentId,
        String question,
        String answer,
        int sourceCount,
        List<SourceReference> sources
) {}
