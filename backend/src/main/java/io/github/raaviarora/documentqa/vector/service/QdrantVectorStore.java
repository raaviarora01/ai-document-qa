package io.github.raaviarora.documentqa.vector.service;

import io.qdrant.client.QdrantClient;
import io.qdrant.client.grpc.JsonWithInt;
import static io.qdrant.client.PointIdFactory.id;
import static io.qdrant.client.ValueFactory.value;
import static io.qdrant.client.VectorsFactory.vectors;

import io.qdrant.client.grpc.Points;
import io.qdrant.client.grpc.Common.Filter;
import io.qdrant.client.grpc.Points.ScoredPoint;
import io.qdrant.client.grpc.Points.SearchPoints;

import java.util.concurrent.ExecutionException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutionException;

import static io.qdrant.client.ConditionFactory.matchKeyword;

@Service
public class QdrantVectorStore {

    private final QdrantClient client;
    private final String collectionName;
    private final int dimensions;

    public QdrantVectorStore(QdrantClient client, @Value("${app.qdrant.collection}") String collectionName, @Value("${app.embedding.dimensions}") int dimensions) {
        this.client = client;
        this.collectionName = collectionName;
        this.dimensions = dimensions;
    }

    public void saveChunk(UUID documentId, int chunkIndex, int pageNumber, String text, List<Float> embedding){
        if(embedding == null || embedding.size() != dimensions) {
            throw new IllegalArgumentException("Invalid embedding dimensions");
        }

        // Convert List<Float> to primitive float[]
        float[] vector = new float[embedding.size()];

        for(int i=0; i<embedding.size(); i++){
            vector[i] = embedding.get(i);
        }

        // A point ID identifies one stored chunk
        UUID pointId = UUID.randomUUID();

        // Payload stores searchable metadata and original text
        Map<String, JsonWithInt.Value> payload = Map.of(
                "documentId", value(documentId.toString()),
                "chunkIndex", value(chunkIndex),
                "pageNumber", value(pageNumber),
                "text", value(text)
        );

        Points.PointStruct point = Points.PointStruct.newBuilder()
                .setId(id(pointId))
                .setVectors(vectors(vector))
                .putAllPayload(payload)
                .build();

        try{
            // Wait for Qdrant to finish the write operation
            client.upsertAsync(collectionName, List.of(point), Duration.ofSeconds(30)).get();
        } catch (InterruptedException e){
            Thread.currentThread().interrupt();

            throw new IllegalStateException("Vector storage interrupted", e);
        } catch (ExecutionException e){
            throw new IllegalStateException("Failed to store vector in Qdrant", e);
        }
    }

    public List<ScoredPoint> searchSimilar(UUID documentId, List<Float> queryEmbedding, int topK) {

        // Ensure query vector matches collection dimensions
        if(queryEmbedding == null || queryEmbedding.size() != dimensions) {
            throw new IllegalArgumentException("Invalid query embedding dimensions");
        }

        // Only search points belonging to this document.
        Filter filter = Filter.newBuilder()
                .addMust(
                        matchKeyword(
                                "documentId",
                                documentId.toString()
                        )
                )
                .build();

        // Build the vector similarity search request
        SearchPoints request = SearchPoints.newBuilder()
                .setCollectionName(collectionName)
                .addAllVector(queryEmbedding)
                .setFilter(filter)
                .setLimit(topK)
                .setWithPayload(
                        Points.WithPayloadSelector.newBuilder()
                                .setEnable(true)
                                .build()
                )
                .build();

        try{
            return client.searchAsync(request).get();
        } catch (InterruptedException e){
            Thread.currentThread().interrupt();

            throw new IllegalStateException(
                    "Qdrant search interrupted", e
            );
        } catch (ExecutionException e){
            throw new IllegalStateException(
                    "Qdrant similarity search failed", e
            );
        }
    }

    public void deleteByDocumentId(UUID documentId) {
        Filter filter  = Filter.newBuilder()
                .addMust(matchKeyword("documentId", documentId.toString()))
                .build();

        try {
            client.deleteAsync(collectionName, filter).get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();

            throw new IllegalStateException("Document vector deletion was interrupted", e);

        } catch (ExecutionException e) {
            throw new IllegalStateException("Failed to delete document vectors", e);
        }
    }
}
