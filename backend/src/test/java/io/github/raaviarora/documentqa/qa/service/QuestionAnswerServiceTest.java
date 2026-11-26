package io.github.raaviarora.documentqa.qa.service;

import com.google.genai.gaos.models.decisions.Answer;
import io.github.raaviarora.documentqa.qa.dto.AnswerResponse;
import io.github.raaviarora.documentqa.qa.dto.AskQuestionRequest;
import io.github.raaviarora.documentqa.qa.dto.SourceReference;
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
                        0.89f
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
                        && prompt.contains("Page: 2")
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
    void shouldUseExplicitTopKInsteadOfDefault() {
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

    @Test
    void shouldNotCallGeminiWhenAllChunksAreIrrelevant(){
        UUID docummentId = UUID.randomUUID();
        String question = "What is the capital of Japan?";

        AskQuestionRequest request = new AskQuestionRequest(docummentId, question, 3);

        List<SearchResult> results = List.of(
                new SearchResult(0,1,"Spring Security",0.35f),
                new SearchResult(1,2,"JWT authentication", 0.28f)
        );

        when(retrievalService.search(any(SearchRequest.class)))
                .thenReturn(new SearchResponse(docummentId, question, results.size(), results));

        AnswerResponse response = questionAnswerService.askQuestion(request);

        assertEquals(0, response.sourceCount());
        assertTrue(response.sources().isEmpty());
        assertEquals(RagPromptBuilder.INSUFFICIENT_CONTEXT, response.answer());

        verifyNoInteractions(generationService);
    }

    @Test
    void shouldIncludeOnlyRelevantChunksInPrompt(){
        UUID docummentId = UUID.randomUUID();
        String question = "What is JWT?";

        AskQuestionRequest request = new AskQuestionRequest(docummentId, question, 3);

        List<SearchResult> results = List.of(
                new SearchResult(0,1,"JWT is a signed token.",0.91f),
                new SearchResult(1,2,"Unrelated database configuration", 0.28f)
        );

        when(retrievalService.search(any(SearchRequest.class)))
                .thenReturn(new SearchResponse(docummentId, question, results.size(), results));

        when(generationService.generateAnswer(anyString()))
                .thenReturn("JWT is a signed token [1].");

        AnswerResponse response = questionAnswerService.askQuestion(request);

        verify(generationService).generateAnswer(argThat(prompt ->
                prompt.contains("JWT is a signed token.")
                && !prompt.contains("Unrelated database configuration")
        ));
    }

    @Test
    void shouldRejectAnswerWithInvalidCitations(){
        UUID docummentId = UUID.randomUUID();
        String question = "What is JWT?";

        AskQuestionRequest request = new AskQuestionRequest(docummentId, question, 3);

        List<SearchResult> results = List.of(
                new SearchResult(0,1,"JWT is a signed token.",0.91f)
        );

        when(retrievalService.search(any(SearchRequest.class)))
                .thenReturn(new SearchResponse(docummentId, question, results.size(), results));

        when(generationService.generateAnswer(anyString()))
                .thenReturn("JWT is a signed token [9].");

        AnswerResponse response = questionAnswerService.askQuestion(request);

        assertEquals(RagPromptBuilder.INSUFFICIENT_CONTEXT, response.answer());
        assertEquals(0, response.sourceCount());
        assertTrue(response.sources().isEmpty());
    }

    @Test
    void shouldReturnOnlySourcesCitedInAnswer(){
        UUID documentId = UUID.randomUUID();
        String question = "What is JWT?";

        AskQuestionRequest request = new AskQuestionRequest(documentId, question, 3);

        List<SearchResult> results = List.of(
                new SearchResult(4, 1, "JWT is a signed token.", 0.84f),
                new SearchResult(8, 2, "JWT contains claims.", 0.91f),
                new SearchResult(10, 3, "JWT has three sections.", 0.78f)
        );

        when(retrievalService.search(any(SearchRequest.class)))
                .thenReturn(new SearchResponse(documentId, question, results.size(), results));

        when(generationService.generateAnswer(anyString()))
                .thenReturn("JWT contains claims [2].");

        AnswerResponse response = questionAnswerService.askQuestion(request);

        assertEquals(1, response.sourceCount());
        assertEquals(1, response.sources().size());
        assertEquals("JWT contains claims [2].", response.answer());

        SourceReference reference = response.sources().get(0);
        assertEquals(2, reference.pageNumber());
        assertEquals(2, reference.citationNumber());
        assertEquals(8, reference.chunkIndex());
        assertEquals("JWT contains claims.", reference.text());
        assertEquals(0.91f, reference.score());
    }

    @Test
    void shouldHandleModelInsufficientContextResponse(){
        UUID documentId = UUID.randomUUID();
        String question = "What was JWT introduced?";

        AskQuestionRequest request = new AskQuestionRequest(documentId, question, 3);

        List<SearchResult> results = List.of(
                new SearchResult(0, 1, "JWT is a signed token.", 0.84f)
        );

        when(retrievalService.search(any(SearchRequest.class)))
                .thenReturn(new SearchResponse(documentId, question, results.size(), results));

        when(generationService.generateAnswer(anyString()))
                .thenReturn(RagPromptBuilder.INSUFFICIENT_CONTEXT);

        AnswerResponse response = questionAnswerService.askQuestion(request);

        assertEquals(RagPromptBuilder.INSUFFICIENT_CONTEXT, response.answer());
        assertEquals(0, response.sourceCount());
        assertTrue(response.sources().isEmpty());

        verify(generationService).generateAnswer(anyString());
    }

    @Test
    void shouldRejectGeneratedAnswerWithoutCitations(){
        UUID documentId = UUID.randomUUID();
        String question = "What is JWT?";

        AskQuestionRequest request = new AskQuestionRequest(documentId, question, 3);

        List<SearchResult> results = List.of(
                new SearchResult(0, 1, "JWT is a signed token.", 0.84f)
        );

        when(retrievalService.search(any(SearchRequest.class)))
                .thenReturn(new SearchResponse(documentId, question, results.size(), results));

        when(generationService.generateAnswer(anyString()))
                .thenReturn("JWT is a signed token.");

        AnswerResponse response = questionAnswerService.askQuestion(request);

        assertEquals(RagPromptBuilder.INSUFFICIENT_CONTEXT, response.answer());
        assertEquals(0, response.sourceCount());
        assertTrue(response.sources().isEmpty());
        verify(generationService).generateAnswer(anyString());
    }
}
