package io.github.raaviarora.documentqa.vector.config;

import io.qdrant.client.QdrantClient;
import io.qdrant.client.grpc.Collections.Distance;
import io.qdrant.client.grpc.Collections.VectorParams;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class QdrantCollectionInitializer {

    @Bean
    public ApplicationRunner initializeQdrant(QdrantClient client,
                                              @Value("${app.qdrant.collection}") String collection,
                                              @Value("${app.embedding.dimensions}") int dimensions) {
        return args -> {
            boolean exists = client.collectionExistsAsync(collection).get();

            if(!exists) {
                VectorParams vectorParams = VectorParams.newBuilder()
                        .setSize(dimensions)
                        .setDistance(Distance.Cosine)
                        .build();

                client.createCollectionAsync(
                        collection,
                        vectorParams
                ).get();
            }
        };
    }
}
