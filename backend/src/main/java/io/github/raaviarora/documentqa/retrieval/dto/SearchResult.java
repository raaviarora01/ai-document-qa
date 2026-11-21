package io.github.raaviarora.documentqa.retrieval.dto;

public record SearchResult (
        int chunkIndex,
        int pageNumber,
        String text,
        float score
) {}
