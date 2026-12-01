package io.github.raaviarora.documentqa.document.service;

import io.github.raaviarora.documentqa.common.dto.PageResponse;
import io.github.raaviarora.documentqa.document.dto.DocumentResponse;
import io.github.raaviarora.documentqa.document.entity.Document;
import io.github.raaviarora.documentqa.document.entity.DocumentStatus;
import io.github.raaviarora.documentqa.document.exception.DocumentDeletionException;
import io.github.raaviarora.documentqa.document.exception.DocumentNotFoundException;
import io.github.raaviarora.documentqa.document.exception.DocumentNotReadyException;
import io.github.raaviarora.documentqa.document.mapper.DocumentMapper;
import io.github.raaviarora.documentqa.document.repository.DocumentRepository;
import io.github.raaviarora.documentqa.vector.service.QdrantVectorStore;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.data.domain.*;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

public class DocumentManagementServiceTest {

    private DocumentRepository documentRepository;
    private QdrantVectorStore qdrantVectorStore;

    private DocumentManagementService documentManagementService;

    private UUID documentId;
    private Document document;

    private List<DocumentStatus> savedStatuses;

    @BeforeEach
    void setUp() {
        documentRepository = mock(DocumentRepository.class);
        qdrantVectorStore = mock(QdrantVectorStore.class);
        DocumentMapper documentMapper = new DocumentMapper();

        documentManagementService = new DocumentManagementService(
                documentRepository,
                documentMapper,
                qdrantVectorStore
                );

        documentId = UUID.randomUUID();
        document = new Document(
                "test.pdf",
                "application/pdf",
                2048L
        );

        ReflectionTestUtils.setField(
                document,
                "id",
                documentId
        );

        savedStatuses = new ArrayList<>();

        when(documentRepository.save(any(Document.class)))
                .thenAnswer(invocation -> {
                   Document savedDocument = invocation.getArgument(0);
                   savedStatuses.add(savedDocument.getStatus());

                   return savedDocument;
                });
    }

    private void completeDocument() {
        document.markProcessing();
        document.setChunkCount(1);
        document.incrementStoredChunks();
        document.markCompleted();
    }

    @Test
    void shouldReturnDocumentDetailsWhenDocumentExists() {

        // Arrange
        completeDocument();

        when(documentRepository.findById(documentId))
                .thenReturn(Optional.of(document));

        // Act
        DocumentResponse response = documentManagementService.getDocument(documentId);

        // Assert
        assertEquals(documentId, response.documentId());
        assertEquals("test.pdf", response.fileName());
        assertEquals("application/pdf", response.contentType());
        assertEquals(2048L, response.fileSize());

        assertEquals(DocumentStatus.COMPLETED, response.status());
        assertEquals(1, response.chunkCount());
        assertEquals(1, response.storedChunks());
        assertNull(response.failureReason());

        verify(documentRepository).findById(documentId);
        verifyNoInteractions(qdrantVectorStore);
    }

    @Test
    void shouldThrowExceptionWhenDocumentDoesNotExist() {

        when(documentRepository.findById(documentId))
                .thenReturn(Optional.empty());

        assertThrows(DocumentNotFoundException.class,
                () -> documentManagementService.getDocument(documentId));

        verify(documentRepository).findById(documentId);
        verifyNoInteractions(qdrantVectorStore);
    }

    @Test
    void shouldReturnMetadataForFailedDocument() {

        document.markProcessing();
        document.markFailed("Document processing failed");

        when(documentRepository.findById(documentId))
                .thenReturn(Optional.of(document));

        DocumentResponse response = documentManagementService.getDocument(documentId);

        assertEquals(documentId, response.documentId());
        assertEquals(DocumentStatus.FAILED, response.status());
        assertEquals("Document processing failed", response.failureReason());

        verify(documentRepository).findById(documentId);
    }

    @Test
    void shouldReturnPaginatedDocumentsWithoutStatusFilter() {

        completeDocument();

        Sort sort = Sort.by(Sort.Direction.DESC, "createdAt")
                .and(Sort.by(Sort.Direction.ASC, "id"));

        Pageable pageable = PageRequest.of(0, 10, sort);

        Page<Document> documentPage = new PageImpl<>(
                List.of(document),
                pageable,
                1
        );

        when(documentRepository.findAll(any(Pageable.class)))
                .thenReturn(documentPage);

        PageResponse<DocumentResponse> response = documentManagementService.getDocuments(
          0,
          10,
          null,
          "createdAt",
          Sort.Direction.DESC
        );

        assertEquals(1, response.content().size());
        assertEquals(0, response.page());
        assertEquals(10, response.size());
        assertEquals(1L, response.totalElements());
        assertEquals(1, response.totalPages());

        assertTrue(response.first());
        assertTrue(response.last());

        assertEquals(documentId, response.content().getFirst().documentId());

        ArgumentCaptor<Pageable> captor = ArgumentCaptor.forClass(Pageable.class);

        verify(documentRepository).findAll(captor.capture());

        Pageable actualPageable = captor.getValue();
        assertEquals(0, actualPageable.getPageNumber());
        assertEquals(10, actualPageable.getPageSize());

        assertEquals(
                Sort.Direction.DESC,
                actualPageable.getSort()
                        .getOrderFor("createdAt")
                        .getDirection()
        );

        assertEquals(
                Sort.Direction.ASC,
                actualPageable.getSort()
                        .getOrderFor("id")
                        .getDirection()
        );

        verify(documentRepository, never())
                .findByStatus(
                        any(DocumentStatus.class),
                        any(Pageable.class)
                );

        verifyNoInteractions(qdrantVectorStore);
    }

    @Test
    void shouldFilterDocumentsByStatus() {

        completeDocument();

        Pageable pageable = PageRequest.of(0, 10);

        Page<Document> documentPage = new PageImpl<>(
                List.of(document),
                pageable,
                1
        );

        when(documentRepository.findByStatus(
                eq(DocumentStatus.COMPLETED),
                any(Pageable.class)
        )).thenReturn(documentPage);

        PageResponse<DocumentResponse> response = documentManagementService.getDocuments(
          0, 10, DocumentStatus.COMPLETED, "createdAt", Sort.Direction.DESC);

        assertEquals(1, response.content().size());

        assertEquals(DocumentStatus.COMPLETED, response.content().getFirst().status());

        verify(documentRepository).findByStatus(
                eq(DocumentStatus.COMPLETED),
                any(Pageable.class)
        );

        verify(documentRepository, never())
                .findAll(any(Pageable.class));
    }

    @Test
    void shouldReturnEmptyPageWhenNoDocumentsExist() {

        Pageable pageable = PageRequest.of(0, 10);

        when(documentRepository.findAll(any(Pageable.class)))
                .thenReturn(Page.empty(pageable));

        PageResponse<DocumentResponse> response = documentManagementService.getDocuments(
                0, 10, null, "createdAt", Sort.Direction.DESC
        );

        assertTrue(response.content().isEmpty());
        assertEquals(0L, response.totalElements());
        assertEquals(0, response.totalPages());

        assertTrue(response.first());
        assertTrue(response.last());
    }

    @ParameterizedTest
    @CsvSource({
            "-1, 10, createdAt",
            "0, 0, createdAt",
            "-0, -1, createdAt",
            "0, 101, createdAt",
            "0, 10, invalidField"
    })
    void shouldRejectInvalidPaginationParameters(
            int page,
            int size,
            String sortBy
    ) {

        assertThrows(
                IllegalArgumentException.class,
                () -> documentManagementService.getDocuments(
                        page, size, null, sortBy, Sort.Direction.DESC
                )
        );

        verifyNoInteractions(documentRepository, qdrantVectorStore);
    }

    @Test
    void shouldDeleteCompletedDocumentSuccessfully() {

        completeDocument();

        when(documentRepository.findById(documentId))
                .thenReturn(Optional.of(document));

        documentManagementService.deleteDocument(documentId);

        assertEquals(List.of(DocumentStatus.DELETING), savedStatuses);

        InOrder inOrder = inOrder(
                documentRepository,
                qdrantVectorStore
        );

        inOrder.verify(documentRepository)
                .findById(documentId);
        inOrder.verify(documentRepository)
                .save(document);
        inOrder.verify(qdrantVectorStore)
                .deleteByDocumentId(documentId);
        inOrder.verify(documentRepository)
                .delete(document);

        verifyNoMoreInteractions(
                documentRepository,
                qdrantVectorStore
        );
    }

    @Test
    void shouldDeleteFailedDocumentSuccessfully() {

        document.markProcessing();
        document.setChunkCount(3);
        document.incrementStoredChunks();
        document.markFailed("Document processing failed");

        when(documentRepository.findById(documentId))
                .thenReturn(Optional.of(document));

        documentManagementService.deleteDocument(documentId);

        assertEquals(List.of(DocumentStatus.DELETING), savedStatuses);

        verify(qdrantVectorStore)
                .deleteByDocumentId(documentId);
        verify(documentRepository)
                .delete(document);
    }

    @ParameterizedTest
    @EnumSource(
            value = DocumentStatus.class,
            names = {"UPLOADED", "PROCESSING"}
    )
    void shouldRejectDeletionOfActiveDocument(DocumentStatus status) {

        if(status == DocumentStatus.PROCESSING){
            document.markProcessing();
        }

        when(documentRepository.findById(documentId))
                .thenReturn(Optional.of(document));

        assertThrows(DocumentNotReadyException.class,
                () -> documentManagementService.deleteDocument(documentId)
        );

        assertEquals(status, document.getStatus());

        verify(documentRepository).findById(documentId);
        verify(documentRepository, never()).save(any(Document.class));
        verify(documentRepository, never()).delete(any(Document.class));
        verifyNoInteractions(qdrantVectorStore);
    }

    @Test
    void shouldRejectDeletionWhenDocumentDoesNotExist() {

        when(documentRepository.findById(documentId))
                .thenReturn(Optional.empty());

        assertThrows(DocumentNotFoundException.class,
                () -> documentManagementService.deleteDocument(documentId)
        );

        verify(documentRepository).findById(documentId);
        verify(documentRepository, never()).save(any(Document.class));
        verify(documentRepository, never()).delete(any(Document.class));
        verifyNoInteractions(qdrantVectorStore);
    }

    @Test
    void shouldRetainDeletingStatusWhenVectorDeletionFails() {

        completeDocument();

        when(documentRepository.findById(documentId))
                .thenReturn(Optional.of(document));

        RuntimeException expectedException = new RuntimeException("Qdrant unavailable");

        doThrow(expectedException)
                .when(qdrantVectorStore)
                .deleteByDocumentId(documentId);

        DocumentDeletionException exception = assertThrows(
                DocumentDeletionException.class,
                () -> documentManagementService.deleteDocument(documentId)
        );

        assertSame(expectedException, exception.getCause());
        assertEquals(DocumentStatus.DELETING, document.getStatus());
        assertEquals(List.of(DocumentStatus.DELETING), savedStatuses);

        verify(qdrantVectorStore).deleteByDocumentId(documentId);
        verify(documentRepository, never()).delete(any(Document.class));
    }

    @Test
    void shouldRetainDeletingStatusWhenMetadataDeletionFails() {

        completeDocument();

        when(documentRepository.findById(documentId))
                .thenReturn(Optional.of(document));

        RuntimeException expectedException =
                new RuntimeException("Database deletion failed");

        doThrow(expectedException)
                .when(documentRepository)
                .delete(document);

        DocumentDeletionException exception = assertThrows(
                DocumentDeletionException.class,
                () -> documentManagementService.deleteDocument(documentId)
        );

        assertSame(
                expectedException,
                exception.getCause()
        );

        assertEquals(
                List.of(DocumentStatus.DELETING),
                savedStatuses
        );

        assertEquals(
                DocumentStatus.DELETING,
                document.getStatus()
        );

        verify(qdrantVectorStore)
                .deleteByDocumentId(documentId);

        verify(documentRepository)
                .delete(document);
    }

    @Test
    void shouldRetryDeletionWhenDocumentIsAlreadyDeleting() {

        completeDocument();

        document.markDeleting();

        when(documentRepository.findById(documentId))
                .thenReturn(Optional.of(document));

        documentManagementService.deleteDocument(documentId);

        verify(documentRepository, never())
                .save(any(Document.class));

        verify(qdrantVectorStore)
                .deleteByDocumentId(documentId);

        verify(documentRepository)
                .delete(document);

        assertTrue(savedStatuses.isEmpty());
    }

    @Test
    void shouldNotDeleteVectorsWhenStatusUpdateFails() {

        completeDocument();

        when(documentRepository.findById(documentId))
                .thenReturn(Optional.of(document));

        RuntimeException expectedException =
                new RuntimeException("Database unavailable");

        when(documentRepository.save(document))
                .thenThrow(expectedException);

        DocumentDeletionException exception = assertThrows(
                DocumentDeletionException.class,
                () -> documentManagementService.deleteDocument(documentId)
        );

        assertSame(
                expectedException,
                exception.getCause()
        );

        verify(documentRepository).save(document);

        verifyNoInteractions(qdrantVectorStore);

        verify(documentRepository, never())
                .delete(any(Document.class));
    }
}
