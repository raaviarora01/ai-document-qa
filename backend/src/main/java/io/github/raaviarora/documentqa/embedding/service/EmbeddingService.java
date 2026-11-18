package io.github.raaviarora.documentqa.embedding.service;

import java.util.List;

public interface EmbeddingService {

    // Prepares document chunks for storage
    List<Float> embedDocument(String text);

    // Prepares user questions for comparison with those chunks
    List<Float> embedQuery(String question);
}
