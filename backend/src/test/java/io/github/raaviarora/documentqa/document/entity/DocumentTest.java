package io.github.raaviarora.documentqa.document.entity;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class DocumentTest {

    private Document document;

    @BeforeEach
    void setUp(){
        document = new Document(
                "micorservices.pdf",
                "application/pdf",
                2048L
        );
    }

    @Test
    void shouldInitializeDocumentWithUploadedStatus(){
        assertEquals(DocumentStatus.UPLOADED, document.getStatus());
        assertEquals("micorservices.pdf", document.getFileName());
        assertEquals("application/pdf", document.getContentType());
        assertEquals(2048L, document.getFileSize());
        assertEquals(0, document.getChunkCount());
        assertEquals(0, document.getStoredChunks());
        assertNull(document.getFailureReason());
    }

    @Test
    void shouldMarkDocumentAsProcessing(){
        document.markProcessing();
        assertEquals(DocumentStatus.PROCESSING, document.getStatus());
    }

    @Test
    void shouldCompleteDocumentWhenAllChunksAreStored(){
        document.markProcessing();
        document.setChunkCount(2);

        document.incrementStoredChunks();
        document.incrementStoredChunks();

        document.markCompleted();

        assertEquals(DocumentStatus.COMPLETED, document.getStatus());
        assertEquals(2, document.getStoredChunks());
        assertNull(document.getFailureReason());
    }

    @Test
    void shouldRejectCompletionWhenChunksAreMissing(){
        document.markProcessing();
        document.setChunkCount(3);
        document.incrementStoredChunks();

        assertThrows(IllegalStateException.class, document::markCompleted);

        assertEquals(DocumentStatus.PROCESSING, document.getStatus());
    }

    @Test
    void shouldPreserveChunkCountWhenProcessingFails(){
        document.markProcessing();
        document.setChunkCount(5);

        document.incrementStoredChunks();
        document.incrementStoredChunks();

        document.markFailed("Embedding generation failed");

        assertEquals(DocumentStatus.FAILED, document.getStatus());
        assertEquals(5, document.getChunkCount());
        assertEquals(2, document.getStoredChunks());
        assertEquals("Embedding generation failed", document.getFailureReason());
    }

    @Test
    void shouldRejectStoredChunksBeyondTotalCount(){
        document.markProcessing();
        document.setChunkCount(1);

        document.incrementStoredChunks();

        assertThrows(IllegalStateException.class, document::incrementStoredChunks);

        assertEquals(1, document.getStoredChunks());
    }

    @Test
    void shouldRejectInvalidStatusTransition(){
        assertThrows(IllegalStateException.class, document::markCompleted);

        assertEquals(DocumentStatus.UPLOADED, document.getStatus());
    }

    @Test
    void shouldMarkCompletedDocumentAsDeleting() {

        document.markProcessing();
        document.setChunkCount(1);
        document.incrementStoredChunks();
        document.markCompleted();

        document.markDeleting();

        assertEquals(
                DocumentStatus.DELETING,
                document.getStatus()
        );
    }

    @Test
    void shouldMarkFailedDocumentAsDeleting() {

        document.markProcessing();
        document.markFailed("Processing failed");

        document.markDeleting();

        assertEquals(
                DocumentStatus.DELETING,
                document.getStatus()
        );
    }

    @Test
    void shouldRejectDeletingUploadedDocument() {

        assertThrows(
                IllegalStateException.class,
                document::markDeleting
        );
    }

    @Test
    void shouldRejectDeletingProcessingDocument() {

        document.markProcessing();

        assertThrows(
                IllegalStateException.class,
                document::markDeleting
        );
    }

    @Test
    void shouldAllowRepeatedMarkDeletingCalls() {

        document.markProcessing();
        document.markFailed("Processing failed");

        document.markDeleting();
        document.markDeleting();

        assertEquals(
                DocumentStatus.DELETING,
                document.getStatus()
        );
    }
}
