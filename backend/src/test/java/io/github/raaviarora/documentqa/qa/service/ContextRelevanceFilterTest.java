package io.github.raaviarora.documentqa.qa.service;

import io.github.raaviarora.documentqa.retrieval.dto.SearchResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class ContextRelevanceFilterTest {

    private ContextRelevanceFilter relevanceFilter;

    @BeforeEach
    void setUp(){
        relevanceFilter = new ContextRelevanceFilter(0.65f);
    }

    @Test
    void shouldRemoveLowRelevanceChunks(){
        List<SearchResult> results = List.of(
                new SearchResult(0, 1, "Text A", 0.91f),
                new SearchResult(1, 2, "Text B", 0.72f),
                new SearchResult(2, 3, "Text C", 0.42f)
        );

        List<SearchResult> filtered = relevanceFilter.filter(results);

        assertEquals(2, filtered.size());
        assertEquals(0, filtered.get(0).chunkIndex());
        assertEquals(1, filtered.get(1).chunkIndex());
    }

    @Test
    void shouldIncludeChunkAtExactThreshold(){
        List<SearchResult> results = List.of(
                new SearchResult(0, 1, "Text A", 0.91f),
                new SearchResult(1, 2, "Text B", 0.65f)
        );

        List<SearchResult> filtered = relevanceFilter.filter(results);

        assertEquals(2, filtered.size());
        assertEquals(0, filtered.get(0).chunkIndex());
        assertEquals(1, filtered.get(1).chunkIndex());
    }

    @Test
    void shouldReturnEmptyListWhenAllChunksAreIrrelevant(){
        List<SearchResult> results = List.of(
                new SearchResult(0, 1, "Text A", 0.40f),
                new SearchResult(1, 2, "Text B", 0.35f)
        );

        List<SearchResult> filtered = relevanceFilter.filter(results);

        assertTrue(filtered.isEmpty());
    }

    @Test
    void shouldHandleEmptyResults(){
        List<SearchResult> filtered = relevanceFilter.filter(List.of());

        assertTrue(filtered.isEmpty());
    }

    @Test
    void shouldRejectInvalidThreshold(){
        assertThrows(IllegalArgumentException.class, () -> new ContextRelevanceFilter(1.5f));
    }
}
