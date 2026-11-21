package io.github.raaviarora.documentqa.retrieval.service;

import io.github.raaviarora.documentqa.embedding.service.EmbeddingService;
import io.github.raaviarora.documentqa.retrieval.dto.SearchRequest;
import io.github.raaviarora.documentqa.retrieval.dto.SearchResponse;
import io.github.raaviarora.documentqa.retrieval.dto.SearchResult;
import io.github.raaviarora.documentqa.vector.service.QdrantVectorStore;
import io.qdrant.client.grpc.Points;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class RetrievalService {

    private final EmbeddingService embeddingService;
    private final QdrantVectorStore vectorStore;

    public RetrievalService(EmbeddingService embeddingService, QdrantVectorStore vectorStore) {
        this.embeddingService = embeddingService;
        this.vectorStore = vectorStore;
    }

    public SearchResponse search(SearchRequest request){

        // 1. Convert the question into a query embedding
        List<Float> queryEmbedding = embeddingService.embedQuery(request.question());

        // 2. Search Qdrant with document filtering
        List<Points.ScoredPoint> matches = vectorStore.searchSimilar(
                request.documentId(),
                queryEmbedding,
                request.topK()
        );

        // 3. Convert Qdrant results into API DTOs
        List<SearchResult> results = matches.stream()
                .map(point -> new SearchResult(
                        (int) point.getPayloadMap().get("chunkIndex").getIntegerValue(),
                        (int) point.getPayloadMap().get("pageNumber").getIntegerValue(),
                        point.getPayloadMap().get("text").getStringValue(),
                        point.getScore()
                )).toList();

        // 4. Return the final response
        return new SearchResponse(request.documentId(), request.question(), results.size(), results);
    }
}
