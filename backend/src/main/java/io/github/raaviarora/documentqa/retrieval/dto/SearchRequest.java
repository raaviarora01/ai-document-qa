package io.github.raaviarora.documentqa.retrieval.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record SearchRequest (

    @NotNull(message = "Document ID is required")
    UUID documentId,

    @NotNull(message = "Question cannot be blank")
    @Size(max = 2000)
    String question,

    @Min(value = 1, message = "Tok K must be at least 1")
    @Max(value = 20, message = "Tok K cannot exceed 20")
    Integer topK
) {
    public SearchRequest {
        if (topK == null) {
            topK = 5;
        }
    }
}
