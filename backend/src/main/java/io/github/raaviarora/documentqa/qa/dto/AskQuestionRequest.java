package io.github.raaviarora.documentqa.qa.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record AskQuestionRequest (
        @NotNull
        UUID documentId,

        @NotNull
        @Size(max = 2000)
        String question,

        @Min(1)
        @Max(20)
        Integer topK
){}
