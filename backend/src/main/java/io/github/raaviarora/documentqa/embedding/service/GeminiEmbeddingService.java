package io.github.raaviarora.documentqa.embedding.service;

import com.google.genai.Client;
import com.google.genai.types.EmbedContentConfig;
import com.google.genai.types.EmbedContentResponse;
import io.github.raaviarora.documentqa.embedding.exception.EmbeddingException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class GeminiEmbeddingService implements EmbeddingService {

    private final Client client;
    private final String model;
    private final int dimensions;

    public GeminiEmbeddingService(Client client, @Value("${app.embedding.model}") String model, @Value("${app.embedding.dimensions}") int dimensions) {
        this.client = client;
        this.model = model;
        this.dimensions = dimensions;
    }

    @Override
    public List<Float> embedDocument(String text) {
        return generateEmbedding(text, "RETRIEVAL_DOCUMENT");
    }

    @Override
    public List<Float> embedQuery(String question) {
        return generateEmbedding(question, "RETRIEVAL_QUERY");
    }

    private List<Float> generateEmbedding(String text, String taskType){
        if(text == null || text.isBlank()){
            throw new IllegalArgumentException("Embedding input must not be empty");
        }

        try{
            EmbedContentConfig config = EmbedContentConfig.builder()
                    .taskType(taskType)
                    .outputDimensionality(dimensions)
                    .build();

            EmbedContentResponse response = client.models.embedContent(
                    model,
                    text,
                    config
            );

            var embeddings = response.embeddings()
                    .orElseThrow(() ->
                            new EmbeddingException("No embeddings returned by Gemini"
                            )
                    );

            if(embeddings.size() != 1){
                throw new EmbeddingException("Expected exactly one embedding");
            }

            List<Float> vector = embeddings.get(0)
                    .values()
                    .orElseThrow(() ->
                            new EmbeddingException("Embedding vector is missing")
                    );

            if(vector.size() != dimensions) {
                throw new EmbeddingException("Unexpected embedding dimensions: " + vector.size());
            }

            return vector;
        } catch (EmbeddingException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new EmbeddingException("Failed to generate embedding", e);
        }
    }
}
