package io.github.raaviarora.documentqa.qa.service;

import com.google.genai.gaos.models.decisions.Answer;
import io.github.raaviarora.documentqa.qa.dto.AnswerResponse;
import io.github.raaviarora.documentqa.qa.dto.AskQuestionRequest;
import io.github.raaviarora.documentqa.qa.dto.SourceReference;
import io.github.raaviarora.documentqa.qa.prompt.RagPromptBuilder;
import io.github.raaviarora.documentqa.retrieval.dto.SearchRequest;
import io.github.raaviarora.documentqa.retrieval.dto.SearchResponse;
import io.github.raaviarora.documentqa.retrieval.service.RetrievalService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.IntStream;

@Service
public class QuestionAnswerService {

    private final RetrievalService retrievalService;
    private final RagPromptBuilder promptBuilder;
    private final AnswerGenerationService answerGenerationService;
    private final int defaultTopK;

    public QuestionAnswerService(
            RetrievalService retrievalService,
            RagPromptBuilder promptBuilder,
            AnswerGenerationService answerGenerationService,
            @Value("${app.rag.default-top-k:5}") int defaultTopK
    ) {
        this.retrievalService = retrievalService;
        this.promptBuilder = promptBuilder;
        this.answerGenerationService = answerGenerationService;
        this.defaultTopK = defaultTopK;
    }

    public AnswerResponse askQuestion(AskQuestionRequest request) {

        // Step 1: Resolve Top-K
        int topK = request.topK() == null ? defaultTopK : request.topK();

        // Step 2: Retrieve relevant chunks
        SearchRequest searchRequest = new SearchRequest(request.documentId(), request.question(), topK);

        SearchResponse searchResponse = retrievalService.search(searchRequest);

        // Step 3: Convert retrieved chunks into source references
        List<SourceReference> sources = IntStream.range(0, searchResponse.results().size())
                .mapToObj(i -> {
                    var result = searchResponse.results().get(i);

                    return new SourceReference(
                            i+1,
                            result.chunkIndex(),
                            result.pageNumber(),
                            result.text(),
                            result.score()
                    );
                })
                .toList();

        // Step 4: Handle documents with no retrieved chunks
        if(sources.isEmpty()) {
            return new AnswerResponse(
                    request.documentId(),
                    request.question(),
                    "I couldn't find enough information in " +
                            "the uploaded document to answer this question",
                    0,
                    List.of()
            );
        }

        // Step 5: Build RAG prompt
        String prompt = promptBuilder.buildPrompt(request.question(), sources);

        // Step 6: Generate answer using Gemini
        String answer = answerGenerationService.generateAnswer(prompt);

        // Step 7: Return answer and supporting sources
        return new AnswerResponse(
                request.documentId(),
                request.question(),
                answer,
                sources.size(),
                sources
        );
    }
}
