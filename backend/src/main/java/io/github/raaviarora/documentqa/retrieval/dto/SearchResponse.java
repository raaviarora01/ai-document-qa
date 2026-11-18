package io.github.raaviarora.documentqa.retrieval.dto;

import java.util.List;
import java.util.UUID;

public record SearchResponse (
        UUID documentId,
        String question,
        int resultCount,
        List<SearchResult> results
) {}
