package io.github.raaviarora.documentqa.document.service;

import io.github.raaviarora.documentqa.document.chunk.DocumentChunk;
import io.github.raaviarora.documentqa.document.chunk.TextChunker;
import io.github.raaviarora.documentqa.document.dto.DocumentUploadResponse;
import io.github.raaviarora.documentqa.document.entity.Document;
import io.github.raaviarora.documentqa.document.entity.DocumentStatus;
import io.github.raaviarora.documentqa.document.exception.InvalidDocumentException;
import io.github.raaviarora.documentqa.document.extractor.DocumentTextExtractor;
import io.github.raaviarora.documentqa.document.model.DocumentPage;
import io.github.raaviarora.documentqa.document.repository.DocumentRepository;
import io.github.raaviarora.documentqa.embedding.service.EmbeddingService;
import io.github.raaviarora.documentqa.vector.service.QdrantVectorStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.util.ReflectionTestUtils;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class DocumentServiceTest {

    private DocumentTextExtractor documentTextExtractor;
    private EmbeddingService embeddingService;
    private QdrantVectorStore qdrantVectorStore;
    private TextChunker textChunker;
    private DocumentRepository documentRepository;

    private DocumentService documentService;

    private UUID documentId;
    private List<DocumentStatus> savedStatuses;

    @BeforeEach
    void setUp() {
        documentTextExtractor = mock(DocumentTextExtractor.class);
        embeddingService = mock(EmbeddingService.class);
        qdrantVectorStore = mock(QdrantVectorStore.class);
        textChunker = mock(TextChunker.class);
        documentRepository = mock(DocumentRepository.class);

        documentService = new DocumentService(documentTextExtractor, embeddingService, qdrantVectorStore, textChunker, documentRepository);

        documentId = UUID.randomUUID();
        savedStatuses = new ArrayList<>();

        when(documentRepository.save(any(Document.class)))
                .thenAnswer(invocation -> {
                    Document document = invocation.getArgument(0);

                    if(document.getId() == null){
                        ReflectionTestUtils.setField(
                                document,
                                "id",
                                documentId
                        );
                    }
                    savedStatuses.add(document.getStatus());
                    return document;
                });
    }

    @Test
    void shouldPersistCompletedDocumentAfterSuccessfulUpload(){

        // Arrange
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                "application/pdf",
                "%PDF-1.7test content".getBytes(StandardCharsets.UTF_8)
        );

        List<DocumentPage> pages = List.of(new DocumentPage(1, "JWT is a signed token"));

        List<DocumentChunk> chunks = List.of(
                new DocumentChunk(0,1, "JWT is a signed token")
        );

        List<Float> embedding = List.of(0.1f, 0.2f, 0.3f);

        when(documentTextExtractor.extractPages(file))
                .thenReturn(pages);

        when(textChunker.chunkPages(pages))
                .thenReturn(chunks);

        when(embeddingService.embedDocument("JWT is a signed token"))
                .thenReturn(embedding);

        // Act
        DocumentUploadResponse response = documentService.uploadDocument(file);

        // Assert
        assertEquals(documentId.toString(), response.documentId());
        assertEquals(1, response.chunkCount());
        assertEquals(1, response.storedChunks());

        assertEquals(List.of(
                DocumentStatus.UPLOADED,
                DocumentStatus.PROCESSING,
                DocumentStatus.COMPLETED
        ), savedStatuses);

        verify(qdrantVectorStore).saveChunk(
                documentId,
                0,
                1,
                "JWT is a signed token",
                embedding
        );

        verify(documentRepository, times(3))
                .save(any(Document.class));

        verify(documentRepository, atLeastOnce())
                .save(argThat(document ->
                        document.getStatus() == DocumentStatus.COMPLETED
                        && document.getChunkCount() == 1
                        && document.getStoredChunks() == 1
                ));
    }

    @Test
    void shouldPersistFailedStatusWhenNoChunksAreGenerated(){
        // Arrange
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                "application/pdf",
                "%PDF-1.7test content".getBytes(StandardCharsets.UTF_8)
        );

        List<DocumentPage> pages = List.of(new DocumentPage(1, ""));

        when(documentTextExtractor.extractPages(file))
                .thenReturn(pages);

        when(textChunker.chunkPages(pages))
                .thenReturn(List.of());

        // Act and Assert
        assertThrows(InvalidDocumentException.class, () -> documentService.uploadDocument(file));

        assertEquals(List.of(
                DocumentStatus.UPLOADED,
                DocumentStatus.PROCESSING,
                DocumentStatus.FAILED
        ), savedStatuses);

        verify(documentRepository, times(3))
                .save(any(Document.class));

        verify(documentRepository, atLeastOnce())
                .save(argThat(document ->
                        document.getStatus() == DocumentStatus.FAILED
                ));

        verifyNoInteractions(embeddingService);
        verifyNoInteractions(qdrantVectorStore);
    }

    @Test
    void shouldPersistPartialChunkCountWhenEmbeddingFails(){

        // Arrange
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                "application/pdf",
                "%PDF-1.7test content".getBytes(StandardCharsets.UTF_8)
        );

        List<DocumentPage> pages = List.of(new DocumentPage(1, "Sample document content"));

        List<DocumentChunk> chunks = List.of(
                new DocumentChunk(0,1, "First chunk"),
                new DocumentChunk(1,1, "Second chunk"),
                new DocumentChunk(2,1, "Third chunk")
        );

        List<Float> embedding = List.of(0.1f, 0.2f, 0.3f);

        when(documentTextExtractor.extractPages(file))
                .thenReturn(pages);

        when(textChunker.chunkPages(pages))
                .thenReturn(chunks);

        // First embedding succeeds, second fails
        RuntimeException expectedException =
                new RuntimeException("Embedding failed");

        when(embeddingService.embedDocument(anyString()))
                .thenReturn(embedding)
                .thenThrow(expectedException);

        // Act
        RuntimeException actualException =  assertThrows(RuntimeException.class,
                () -> documentService.uploadDocument(file)
                );

        // Assert
        assertSame(expectedException, actualException);

        // Verify only the first two chunks reached embedding generation
        verify(embeddingService).embedDocument("First chunk");
        verify(embeddingService).embedDocument("Second chunk");
        verifyNoMoreInteractions(embeddingService);

        // Verify only the first chunk was stored in Qdrant
        verify(qdrantVectorStore).saveChunk(
                documentId,
                0,
                1,
                "First chunk",
                embedding
        );

        verifyNoMoreInteractions(qdrantVectorStore);

        // Verify document metadata persistence
        ArgumentCaptor<Document> captor = ArgumentCaptor.forClass(Document.class);
        verify(documentRepository, times(3)).save(captor.capture());

        Document failedDocument = captor.getValue();

        assertEquals(DocumentStatus.FAILED, failedDocument.getStatus());
        assertEquals(3, failedDocument.getChunkCount());
        assertEquals(1, failedDocument.getStoredChunks());
        assertEquals("Document processing failed", failedDocument.getFailureReason());

        // Verify the sequence of persisted statuses
        assertEquals(List.of(
                DocumentStatus.UPLOADED,
                DocumentStatus.PROCESSING,
                DocumentStatus.FAILED
        ), savedStatuses);
    }

    @Test
    void shouldProcessMultipleChunksSuccessfully(){

        // Arrange
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                "application/pdf",
                "%PDF-1.7test content".getBytes(StandardCharsets.UTF_8)
        );

        List<DocumentPage> pages = List.of(
                new DocumentPage(1, "First page content"),
                new DocumentPage(2, "Second page content")
        );

        List<DocumentChunk> chunks = List.of(
                new DocumentChunk(0,1, "First chunk"),
                new DocumentChunk(1,1, "Second chunk"),
                new DocumentChunk(2,2, "Third chunk")
        );

        List<Float> firstEmbedding = List.of(0.1f, 0.2f, 0.3f);
        List<Float> secondEmbedding = List.of(0.4f, 0.5f, 0.6f);
        List<Float> thirdEmbedding = List.of(0.7f, 0.8f, 0.9f);

        when(documentTextExtractor.extractPages(file))
                .thenReturn(pages);
        when(textChunker.chunkPages(pages))
                .thenReturn(chunks);
        when(embeddingService.embedDocument("First chunk"))
                .thenReturn(firstEmbedding);
        when(embeddingService.embedDocument("Second chunk"))
                .thenReturn(secondEmbedding);
        when(embeddingService.embedDocument("Third chunk"))
                .thenReturn(thirdEmbedding);

        // Act
        DocumentUploadResponse response = documentService.uploadDocument(file);

        // Assert
        assertEquals(documentId.toString(), response.documentId());
        assertEquals(3, response.chunkCount());
        assertEquals(3, response.storedChunks());

        assertEquals(
                List.of(
                        DocumentStatus.UPLOADED,
                        DocumentStatus.PROCESSING,
                        DocumentStatus.COMPLETED
                ), savedStatuses
        );

        // Verify embedding and storage order
        InOrder inOrder = inOrder(
                embeddingService,
                qdrantVectorStore
        );

        inOrder.verify(embeddingService)
                .embedDocument("First chunk");

        inOrder.verify(qdrantVectorStore)
                .saveChunk(documentId, 0, 1,
                        "First chunk", firstEmbedding);

        inOrder.verify(embeddingService)
                .embedDocument("Second chunk");

        inOrder.verify(qdrantVectorStore)
                .saveChunk(documentId, 1, 1,
                        "Second chunk", secondEmbedding);

        inOrder.verify(embeddingService)
                .embedDocument("Third chunk");

        inOrder.verify(qdrantVectorStore)
                .saveChunk(documentId, 2, 2,
                        "Third chunk", thirdEmbedding);

        verifyNoMoreInteractions(embeddingService, qdrantVectorStore);

        // Verify final document metadata
        ArgumentCaptor<Document> captor = ArgumentCaptor.forClass(Document.class);

        verify(documentRepository, times(3))
                .save(captor.capture());

        Document completedDocument = captor.getValue();

        assertEquals(DocumentStatus.COMPLETED, completedDocument.getStatus());

        assertEquals(3, completedDocument.getChunkCount());
        assertEquals(3, completedDocument.getStoredChunks());
        assertNull(completedDocument.getFailureReason());
    }

    @Test
    void shouldRejectEmptyFile(){
        // Arrange
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "empty.pdf",
                "application/pdf",
                new byte[0]
        );

        // Act and Assert
        assertThrows(InvalidDocumentException.class, () -> documentService.uploadDocument(file));

        verifyNoInteractions(
                documentRepository,
                documentTextExtractor,
                textChunker,
                embeddingService,
                qdrantVectorStore
        );

        assertEquals(List.of(), savedStatuses);
    }

    @Test
    void shouldRejectUnsupportedFileType(){
        // Arrange
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                "text/plain",
                "This is a text file".getBytes(StandardCharsets.UTF_8)
        );

        // Act and Assert
        assertThrows(InvalidDocumentException.class,
                () -> documentService.uploadDocument(file));

        verifyNoInteractions(
                documentRepository,
                documentTextExtractor,
                textChunker,
                embeddingService,
                qdrantVectorStore
        );

        assertEquals(List.of(), savedStatuses);
    }

    @Test
    void shouldRejectOversizedFile(){
        // Arrange
        long maxFileSize =  10L * 1024 * 1024;
        MockMultipartFile file = mock(MockMultipartFile.class);

        when(file.isEmpty())
                .thenReturn(false);
        when(file.getOriginalFilename())
                .thenReturn("large.pdf");
        when(file.getContentType())
                .thenReturn("application/pdf");
        when(file.getSize())
                .thenReturn(maxFileSize + 1);

        // Act
        InvalidDocumentException exception = assertThrows(
                InvalidDocumentException.class,
                () -> documentService.uploadDocument(file)
        );

        // Assert
        assertEquals("File size must not exceed 10 MB", exception.getMessage());

        verifyNoInteractions(
                documentRepository,
                documentTextExtractor,
                textChunker,
                embeddingService,
                qdrantVectorStore
        );

        assertEquals(List.of(), savedStatuses);
    }

    @Test
    void shouldPersistFailedStatusWhenExtractionFails(){
        // Arrange
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                "application/pdf",
                "%PDF-1.7test content".getBytes(StandardCharsets.UTF_8)
        );

        InvalidDocumentException expectedException = new InvalidDocumentException("Failed to extract test from PDF");

        when(documentTextExtractor.extractPages(file))
                .thenThrow(expectedException);

        // Act
        InvalidDocumentException actualException = assertThrows(
                InvalidDocumentException.class, () -> documentService.uploadDocument(file)
        );

        // Assert
        assertSame(expectedException, actualException);

        verify(documentTextExtractor).extractPages(file);

        verifyNoInteractions(
                textChunker,
                embeddingService,
                qdrantVectorStore
        );

        assertEquals(
                List.of(
                        DocumentStatus.UPLOADED,
                        DocumentStatus.PROCESSING,
                        DocumentStatus.FAILED
                ), savedStatuses
        );

        ArgumentCaptor<Document> captor =
                ArgumentCaptor.forClass(Document.class);

        verify(documentRepository, times(3))
                .save(captor.capture());

        Document failedDocument = captor.getValue();

        assertEquals(
                DocumentStatus.FAILED,
                failedDocument.getStatus()
        );

        assertEquals(0, failedDocument.getChunkCount());
        assertEquals(0, failedDocument.getStoredChunks());

        assertEquals(
                "Document processing failed",
                failedDocument.getFailureReason()
        );
    }

    @Test
    void shouldPersistPartialChunkCountWhenVectorStorageFails() {

        // Arrange
        MockMultipartFile file = new MockMultipartFile(
                "file",
                "test.pdf",
                "application/pdf",
                "%PDF-1.7test content".getBytes(StandardCharsets.UTF_8)
        );

        List<DocumentPage> pages = List.of(
                new DocumentPage(1, "First page content"),
                new DocumentPage(2, "Second page content")
        );

        List<DocumentChunk> chunks = List.of(
                new DocumentChunk(0, 1, "First chunk"),
                new DocumentChunk(1, 1, "Second chunk"),
                new DocumentChunk(2, 2, "Third chunk")
        );

        List<Float> embedding = List.of(0.1f, 0.2f, 0.3f);

        RuntimeException expectedException = new RuntimeException("Qdrant storage failed");

        when(documentTextExtractor.extractPages(file))
                .thenReturn(pages);

        when(textChunker.chunkPages(pages))
                .thenReturn(chunks);

        when(embeddingService.embedDocument(anyString()))
                .thenReturn(embedding);

        // First storage succeeds, second storage fails
        doNothing()
                .doThrow(expectedException)
                .when(qdrantVectorStore)
                .saveChunk(
                        eq(documentId),
                        anyInt(),
                        anyInt(),
                        anyString(),
                        eq(embedding)
                );

        // Act
        RuntimeException actualException = assertThrows(
                RuntimeException.class,
                () -> documentService.uploadDocument(file)
        );

        //  Assert
        assertSame(expectedException, actualException);

        //  Verify embedding generation
        verify(embeddingService).embedDocument("First chunk");
        verify(embeddingService).embedDocument("Second chunk");
        verify(embeddingService).embedDocument("Third chunk");

        verifyNoMoreInteractions(embeddingService);

        // Verify vector  storage attempts
        verify(qdrantVectorStore)
                .saveChunk(
                        documentId,
                        0,
                        1,
                        "First chunk",
                        embedding
                );

        verify(qdrantVectorStore)
                .saveChunk(
                        documentId,
                        1,
                        1,
                        "Second chunk",
                        embedding
                );

        verify(qdrantVectorStore, never())
                .saveChunk(
                        eq(documentId),
                        eq(2),
                        anyInt(),
                        anyString(),
                        anyList()
                );

        verifyNoMoreInteractions(qdrantVectorStore);

        // Verify document metadata
        ArgumentCaptor<Document> captor =
                ArgumentCaptor.forClass(Document.class);

        verify(documentRepository, times(3))
                .save(captor.capture());

        Document failedDocument = captor.getValue();

        assertEquals(
                DocumentStatus.FAILED,
                failedDocument.getStatus()
        );

        assertEquals(3, failedDocument.getChunkCount());
        assertEquals(1, failedDocument.getStoredChunks());

        assertEquals(
                "Document processing failed",
                failedDocument.getFailureReason()
        );

        assertEquals(
                List.of(
                        DocumentStatus.UPLOADED,
                        DocumentStatus.PROCESSING,
                        DocumentStatus.FAILED
                ),
                savedStatuses
        );
    }
}
