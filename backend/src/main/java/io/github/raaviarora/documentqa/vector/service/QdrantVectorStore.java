package io.github.raaviarora.documentqa.vector.service;

import io.qdrant.client.QdrantClient;
import io.qdrant.client.grpc.JsonWithInt;
import static io.qdrant.client.PointIdFactory.id;
import static io.qdrant.client.ValueFactory.value;
import static io.qdrant.client.VectorsFactory.vectors;

import io.qdrant.client.grpc.Points;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutionException;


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

    public void saveChunk(UUID documentId, int chunkIndex, String text, List<Float> embedding){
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
                "text", value(text)
        );

        Points.PointStruct point = Points.PointStruct.newBuilder()
                .setId(id(pointId))
                .setVectors(vectors(vector))
                .putAllPayload(payload)
                .build();

        try{
            // Wait for Qdrant to finish the write
            client.upsertAsync(collectionName, List.of(point), Duration.ofSeconds(30)).get();
        } catch (InterruptedException e){
            Thread.currentThread().interrupt();

            throw new IllegalStateException("Vector storage interrupted", e);
        } catch (ExecutionException e){
            throw new IllegalStateException("Failed to store vector in Qdrant", e);
        }
    }
}
