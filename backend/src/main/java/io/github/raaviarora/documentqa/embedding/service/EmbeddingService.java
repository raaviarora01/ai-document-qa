package io.github.raaviarora.documentqa.embedding.service;

import java.util.List;

public interface EmbeddingService {

    List<Float> embedDocument(String text);
    List<Float> embedQuery(String question);
}
