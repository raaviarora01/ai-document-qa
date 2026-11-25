package io.github.raaviarora.documentqa.qa.dto;

public record SourceReference(
        int citationNumber,
        int chunkIndex,
        int pageNumber,
        String text,
        float score
) {}
