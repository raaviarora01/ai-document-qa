package io.github.raaviarora.documentqa.qa.service;

import com.google.genai.gaos.models.decisions.Answer;
import io.github.raaviarora.documentqa.qa.dto.AnswerResponse;
import io.github.raaviarora.documentqa.qa.dto.AskQuestionRequest;
import io.github.raaviarora.documentqa.qa.prompt.RagPromptBuilder;
import io.github.raaviarora.documentqa.retrieval.dto.SearchRequest;
import io.github.raaviarora.documentqa.retrieval.dto.SearchResponse;
import io.github.raaviarora.documentqa.retrieval.dto.SearchResult;
import io.github.raaviarora.documentqa.retrieval.service.RetrievalService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

public class QuestionAnswerServiceTest {

    private RetrievalService retrievalService;
    private AnswerGenerationService generationService;
    private QuestionAnswerService questionAnswerService;

    @BeforeEach
    void setUp() {
        retrievalService = mock(RetrievalService.class);
        generationService = mock(AnswerGenerationService.class);

        RagPromptBuilder promptBuilder = new RagPromptBuilder();
        ContextRelevanceFilter relevanceFilter = new ContextRelevanceFilter(0.65f);
        CitationValidator citationValidator = new CitationValidator();

        questionAnswerService = new QuestionAnswerService(
                retrievalService,
                promptBuilder,
                generationService,
                relevanceFilter,
                citationValidator,
                5
        );
    }

    @Test
    void shouldGenerateAnswerWithPageReferences() {
        UUID documentId = UUID.randomUUID();

        AskQuestionRequest request = new AskQuestionRequest(
          documentId,
          "What are microservices?",
          3
        );

        SearchResponse searchResponse = new SearchResponse(
                documentId,
                "What are microservices?",
                1,
                List.of(new SearchResult(
                        4,
                        2,
                        "Microservices is an architectural approach.",
                        0.19f
                ))
        );

        when(retrievalService.search(any(SearchRequest.class)))
                .thenReturn(searchResponse);

        when(generationService.generateAnswer(anyString()))
                .thenReturn("Microservices is an architectural approach [1].");

        AnswerResponse response = questionAnswerService.askQuestion(request);

        assertEquals("Microservices is an architectural approach [1].", response.answer());

        assertEquals(1, response.sourceCount());
        assertEquals(2, response.sources().get(0).pageNumber());
        assertEquals(1, response.sources().get(0).citationNumber());

        verify(generationService, times(1))
                .generateAnswer(argThat(prompt ->
                        prompt.contains("Microservices is an architectural approach.")
                        && prompt.contains("Page 2")
                        && prompt.contains("[1]")
                        ));
    }

    @Test
    void shouldNotCallGeminiWhenNoChunksFound() {
        UUID documentId = UUID.randomUUID();

        AskQuestionRequest request = new AskQuestionRequest(
                documentId,
                "Unknow question",
                null
        );

        when(retrievalService.search(any(SearchRequest.class)))
                .thenReturn(new SearchResponse(
                        documentId,
                        "Unknown question",
                        0,
                        List.of()
                ));

        AnswerResponse response = questionAnswerService.askQuestion(request);

        assertEquals(0, response.sourceCount());
        assertTrue(response.sources().isEmpty());
        assertTrue(response.answer().contains("couldn't find enough information"));

        verifyNoInteractions(generationService);

        verify(retrievalService).search(argThat(search -> search.topK() == 5));

    }

    @Test
    void shoulduSEExplicitTopKInsteadOfDefault() {
        UUID documentId = UUID.randomUUID();

        AskQuestionRequest request = new AskQuestionRequest(
                documentId,
                "What are microservices?",
                3
        );

        when(retrievalService.search(any(SearchRequest.class)))
                .thenReturn(new SearchResponse(
                        documentId,
                        "What are microservices?",
                        0,
                        List.of()
                ));

        questionAnswerService.askQuestion(request);

        verify(retrievalService).search(argThat(searchRequest ->
                searchRequest.topK() == 3
                ));
    }
}
