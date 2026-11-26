package io.github.raaviarora.documentqa.qa.service;

import io.github.raaviarora.documentqa.retrieval.dto.SearchResult;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class ContextRelevanceFilter {

    private final float minSimilarityScore;

    public ContextRelevanceFilter(
            @Value("${app.rag.min-similarity-score:0.65}") float minSimilarityScore ) {
        if(!Float.isFinite(minSimilarityScore) || minSimilarityScore < -1.0f || minSimilarityScore > 1.0f) {
            throw new IllegalArgumentException("Similarity threshold must be between -1 and 1");
        }

        this.minSimilarityScore = minSimilarityScore;
    }

    public List<SearchResult> filter (List<SearchResult> results) {
        return results.stream()
                .filter(result -> result.score() >= minSimilarityScore)
                .toList();
    }
}
