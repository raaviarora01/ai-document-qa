package io.github.raaviarora.documentqa.qa.service;

import com.google.genai.Client;
import com.google.genai.types.GenerateContentResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class GeminiAnswerService implements AnswerGenerationService {

    private final Client client;
    private final String generationModel;

    public GeminiAnswerService(Client client, @Value("${app.gemini.generation-model}") String generationModel) {
        this.client = client;
        this.generationModel = generationModel;
    }

    @Override
    public String generateAnswer(String prompt) {
        try {
            GenerateContentResponse response  = client.models.generateContent(
                    generationModel,
                    prompt,
                    null
            );

            String answer = response.text();

            if(answer == null || answer.isBlank()) {
                throw new IllegalStateException("Gemini returned an empty answer");
            }

            return answer.trim();
        } catch (Exception e) {
            throw new IllegalStateException("Failed to generate answer using Gemini", e);
        }
    }
}
