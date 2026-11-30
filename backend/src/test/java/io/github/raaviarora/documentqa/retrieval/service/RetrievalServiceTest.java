package io.github.raaviarora.documentqa.retrieval.service;

import io.github.raaviarora.documentqa.document.entity.Document;
import io.github.raaviarora.documentqa.document.entity.DocumentStatus;
import io.github.raaviarora.documentqa.document.exception.DocumentNotFoundException;
import io.github.raaviarora.documentqa.document.exception.DocumentNotReadyException;
import io.github.raaviarora.documentqa.document.service.DocumentAccessService;
import io.github.raaviarora.documentqa.embedding.service.EmbeddingService;
import io.github.raaviarora.documentqa.retrieval.dto.SearchRequest;
import io.github.raaviarora.documentqa.retrieval.dto.SearchResponse;
import io.github.raaviarora.documentqa.vector.service.QdrantVectorStore;
import io.qdrant.client.grpc.Points;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

import java.util.List;
import java.util.UUID;

import static io.qdrant.client.ValueFactory.value;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class RetrievalServiceTest {

    private EmbeddingService embeddingService;
    private QdrantVectorStore vectorStore;
    private DocumentAccessService documentAccessService;
    private RetrievalService retrievalService;

    @BeforeEach
    void setUp(){
        embeddingService = mock(EmbeddingService.class);
        vectorStore = mock(QdrantVectorStore.class);
        documentAccessService = mock(DocumentAccessService.class);

        retrievalService = new RetrievalService(embeddingService, vectorStore, documentAccessService);
    }

    /** Utility Methods **/
    private SearchRequest createSearchRequest(UUID documentId) {

        return new SearchRequest(
                documentId,
                "What is JWT?",
                5
        );
    }

    @Test
    void shouldNotGenerateEmbeddingWhenDocumentDoesNotExist(){
        UUID documentId = UUID.randomUUID();

        SearchRequest request = createSearchRequest(documentId);

        when(documentAccessService.requireReadyDocument(documentId))
                .thenThrow(new DocumentNotFoundException(documentId));

        assertThrows(DocumentNotFoundException.class, () -> retrievalService.search(request));
        verify(documentAccessService).requireReadyDocument(documentId);
        verifyNoInteractions(embeddingService);
        verifyNoInteractions(vectorStore);
    }

    @Test
    void shouldNotGenerateEmbeddingWhenDocumentIsNotReady(){
        UUID documentId = UUID.randomUUID();

        SearchRequest request = createSearchRequest(documentId);

        when(documentAccessService.requireReadyDocument(documentId))
                .thenThrow(new DocumentNotReadyException(documentId, DocumentStatus.PROCESSING));

        assertThrows(DocumentNotReadyException.class, () -> retrievalService.search(request));
        verify(documentAccessService).requireReadyDocument(documentId);
        verifyNoInteractions(embeddingService);
        verifyNoInteractions(vectorStore);
    }

    @Test
    void shouldReturnSearchResultsWhenDocumentIsReady(){

        // Arrange
        UUID documentId = UUID.randomUUID();
        String question = "What is JWT?";

        SearchRequest request = createSearchRequest(documentId);

        Document document = new Document("test.pdf", "application/pdf", 1024L);

        document.markProcessing();
        document.setChunkCount(1);
        document.incrementStoredChunks();
        document.markCompleted();

        List<Float> embedding = List.of(0.2f, 0.2f,  0.3f);

        Points.ScoredPoint point = Points.ScoredPoint.newBuilder()
                .setScore(0.92f)
                .putPayload("chunkIndex", value(0))
                .putPayload("pageNumber", value(2))
                .putPayload("text", value("JWT is a signed token"))
                .build();

        when(documentAccessService.requireReadyDocument(documentId))
                .thenReturn(document);

        when(embeddingService.embedQuery(question))
                .thenReturn(embedding);

        when(vectorStore.searchSimilar(documentId, embedding, 5))
                .thenReturn(List.of(point));

        // Act
        SearchResponse response = retrievalService.search(request);

        // Assert
        assertEquals(documentId, response.documentId());
        assertEquals(question, response.question());
        assertEquals(1, response.resultCount());
        assertEquals(1, response.results().size());
        assertEquals(0, response.results().get(0).chunkIndex());
        assertEquals(2, response.results().get(0).pageNumber());
        assertEquals("JWT is a signed token", response.results().get(0).text());
        assertEquals(0.92f, response.results().get(0).score(), 0.0001f);

        // Verify execution order
        InOrder inOrder = inOrder(
                documentAccessService,
                embeddingService,
                vectorStore
        );

        inOrder.verify(documentAccessService)
                .requireReadyDocument(documentId);
        inOrder.verify(embeddingService)
                .embedQuery(question);
        inOrder.verify(vectorStore).searchSimilar(documentId, embedding, 5);
    }

    @Test
    void shouldReturnEmptyResultsWhenNoChunksMatch(){
        // Arrange
        UUID documentId = UUID.randomUUID();
        String question = "What is JWT?";

        SearchRequest request = createSearchRequest(documentId);

        List<Float> embedding = List.of(0.2f, 0.2f,  0.3f);

        when(embeddingService.embedQuery(question))
                .thenReturn(embedding);
        when(vectorStore.searchSimilar(documentId, embedding, 5))
                .thenReturn(List.of());

        // Act
        SearchResponse response = retrievalService.search(request);

        // Assert
        assertEquals(documentId, response.documentId());
        assertEquals(question, response.question());
        assertEquals(0, response.resultCount());
        assertTrue(response.results().isEmpty());

        verify(documentAccessService)
                .requireReadyDocument(documentId);
        verify(embeddingService)
                .embedQuery(question);
        verify(vectorStore)
                .searchSimilar(documentId, embedding, 5);
    }

    @Test
    void shouldNotSearchVectorStoreWhenEmbeddingFails(){
        // Arrange
        UUID documentId = UUID.randomUUID();
        String question = "What is JWT?";

        SearchRequest request = createSearchRequest(documentId);

        RuntimeException expectedException = new RuntimeException("Embedding generation failed");

        when(embeddingService.embedQuery(question))
                .thenThrow(expectedException);

        // Act
        RuntimeException actualException = assertThrows(
                RuntimeException.class,
                () -> retrievalService.search(request)
        );

        // Assert
        assertSame(expectedException, actualException);

        verify(documentAccessService)
                .requireReadyDocument(documentId);
        verify(embeddingService)
                .embedQuery(question);
        verifyNoInteractions(vectorStore);
    }

}
