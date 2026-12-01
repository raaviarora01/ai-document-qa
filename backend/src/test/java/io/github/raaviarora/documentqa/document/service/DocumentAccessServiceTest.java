package io.github.raaviarora.documentqa.document.service;

import io.github.raaviarora.documentqa.document.entity.Document;
import io.github.raaviarora.documentqa.document.exception.DocumentNotFoundException;
import io.github.raaviarora.documentqa.document.exception.DocumentNotReadyException;
import io.github.raaviarora.documentqa.document.repository.DocumentRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

public class DocumentAccessServiceTest {

    private DocumentRepository documentRepository;
    private DocumentAccessService documentAccessService;

    @BeforeEach
    void setUp(){
        documentRepository = mock(DocumentRepository.class);
        documentAccessService = new DocumentAccessService(documentRepository);
    }

    @Test
    void shouldReturnCompletedDocument(){
        // Arrange
        UUID documentId = UUID.randomUUID();

        Document document = new Document(
                "test.pdf",
                "application/pdf",
                1024L
        );

        document.markProcessing();
        document.setChunkCount(1);
        document.incrementStoredChunks();
        document.markCompleted();

        when(documentRepository.findById(documentId))
                .thenReturn(Optional.of(document));

        // Act
        Document result = documentAccessService.requireReadyDocument(documentId);

        // Assert
        assertSame(document, result);
        verify(documentRepository).findById(documentId);
    }

    @Test
    void shouldThrowExceptionWhenDocumentDoesNotExist(){
        UUID documentId = UUID.randomUUID();

        when(documentRepository.findById(documentId))
                .thenReturn(Optional.empty());

        assertThrows(DocumentNotFoundException.class, () -> documentAccessService.requireReadyDocument(documentId));

        verify(documentRepository).findById(documentId);
    }

    @Test
    void shouldRejectDocumentStillBeingProcessed(){
        UUID documentId = UUID.randomUUID();

        Document document = new Document(
                "test.pdf",
                "application/pdf",
                1024L
        );

        document.markProcessing();

        when(documentRepository.findById(documentId))
                .thenReturn(Optional.of(document));

        assertThrows(DocumentNotReadyException.class, () -> documentAccessService.requireReadyDocument(documentId));
    }

    @Test
    void shouldRejectFailedDocument(){
        UUID documentId = UUID.randomUUID();

        Document document = new Document(
                "test.pdf",
                "application/pdf",
                1024L
        );

        document.markProcessing();
        document.markFailed("Processing failed");

        when(documentRepository.findById(documentId))
                .thenReturn(Optional.of(document));

        assertThrows(DocumentNotReadyException.class, () -> documentAccessService.requireReadyDocument(documentId));
    }

    @Test
    void shouldRejectDocumentWhenDeletionIsInProgress() {

        UUID documentId = UUID.randomUUID();

        Document document = new Document(
                "test.pdf",
                "application/pdf",
                1024L
        );

        document.markProcessing();

        document.setChunkCount(1);

        document.incrementStoredChunks();

        document.markCompleted();

        document.markDeleting();

        when(documentRepository.findById(documentId))
                .thenReturn(Optional.of(document));

        assertThrows(
                DocumentNotReadyException.class,
                () -> documentAccessService
                        .requireReadyDocument(documentId)
        );

        verify(documentRepository)
                .findById(documentId);
    }

}
