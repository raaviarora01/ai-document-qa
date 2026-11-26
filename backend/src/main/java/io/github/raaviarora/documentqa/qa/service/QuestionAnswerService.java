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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.IntStream;

@Service
public class QuestionAnswerService {

    private  static final Logger log = LoggerFactory.getLogger(QuestionAnswerService.class);

    private final RetrievalService retrievalService;
    private final RagPromptBuilder promptBuilder;
    private final AnswerGenerationService answerGenerationService;
    private final ContextRelevanceFilter contextRelevanceFilter;
    private final CitationValidator citationValidator;
    private final int defaultTopK;

    public QuestionAnswerService(
            RetrievalService retrievalService,
            RagPromptBuilder promptBuilder,
            AnswerGenerationService answerGenerationService,
            ContextRelevanceFilter contextRelevanceFilter,
            CitationValidator citationValidator,
            @Value("${app.rag.default-top-k:5}") int defaultTopK
    ) {
        this.retrievalService = retrievalService;
        this.promptBuilder = promptBuilder;
        this.answerGenerationService = answerGenerationService;
        this.contextRelevanceFilter = contextRelevanceFilter;
        this.citationValidator = citationValidator;
        this.defaultTopK = defaultTopK;
    }

    public AnswerResponse askQuestion(AskQuestionRequest request) {

        // Step 1: Resolve Top-K
        int topK = request.topK() == null ? defaultTopK : request.topK();

        // Step 2: Retrieve relevant chunks
        SearchRequest searchRequest = new SearchRequest(request.documentId(), request.question(), topK);

        SearchResponse searchResponse = retrievalService.search(searchRequest);

        searchResponse.results().forEach(result ->
                log.debug("Retrieved chunk: {}, page: {}, score: {}",
                        result.chunkIndex(),
                        result.pageNumber(),
                        result.score()
                        )
                );

        // Step 3: Filter irrelevant chunks
        List<SearchResult> relevantResults = contextRelevanceFilter.filter(searchResponse.results());

        log.info("Document: {}, retrieved chunks: {}, relevant chunks: {}", request.documentId(), searchResponse.results().size(), relevantResults.size());

        // Step 4: Handle insufficient context
        if(relevantResults.isEmpty()) {
            log.info("No relevant context found for document: {}", request.documentId());

            return insufficientContextResponse(request);
        }

        // Step 5: Create source references
        List<SourceReference> sources = createSourceReferences(relevantResults);

        // Step 6: Build RAG prompt
        String prompt = promptBuilder.buildPrompt(request.question(), sources);

        // Step 7: Generate answer using Gemini
        String answer = answerGenerationService.generateAnswer(prompt);

        // Step 8: Check model's insufficient-context response
        if(RagPromptBuilder.INSUFFICIENT_CONTEXT.equals(answer == null ? null : answer.trim())) {
            log.info("Model reported insufficient context for document: {}",
                    request.documentId());

            return insufficientContextResponse(request);
        }

        // Step 9: Validate citations
        if(!citationValidator.isValid(answer, sources)){
            log.warn("Citation validation failed for document: {}", request.documentId());

            return insufficientContextResponse(request);
        }

        // Step 10: Keep only cited sources
        List<SourceReference> citedSources = citationValidator.getCitedSources(answer, sources);

        // Step 11: Return answer and supporting sources
        return new AnswerResponse(
                request.documentId(),
                request.question(),
                answer,
                citedSources.size(),
                citedSources
        );
    }

    private AnswerResponse insufficientContextResponse(AskQuestionRequest request) {
        return new AnswerResponse(
                request.documentId(),
                request.question(),
                RagPromptBuilder.INSUFFICIENT_CONTEXT,
                0,
                List.of()
        );
    }

    private List<SourceReference> createSourceReferences(List<SearchResult> results) {
        return IntStream.range(0, results.size())
                .mapToObj(index -> {
                    SearchResult result = results.get(index);

                    return new SourceReference(
                            index + 1,
                            result.chunkIndex(),
                            result.pageNumber(),
                            result.text(),
                            result.score()
                    );
                })
                .toList();
    }

}
