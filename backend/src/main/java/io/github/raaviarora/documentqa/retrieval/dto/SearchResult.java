package io.github.raaviarora.documentqa.retrieval.dto;

public record SearchResult (
        int chunkIndex,
        String text,
        float score
) {}
