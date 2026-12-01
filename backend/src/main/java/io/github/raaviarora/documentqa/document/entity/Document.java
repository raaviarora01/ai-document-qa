package io.github.raaviarora.documentqa.document.entity;

import jakarta.persistence.*;

import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "documents")
public class Document {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "file_name", nullable = false, length=255)
    private String fileName;

    @Column(name = "content_type", nullable = false, length=100)
    private String contentType;

    @Column(name = "file_size", nullable = false)
    private long fileSize;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private DocumentStatus status;

    @Column(name = "chunk_count", nullable = false)
    private int chunkCount;

    @Column(name = "stored_chunks", nullable = false)
    private int storedChunks;

    @Column(name = "failure_reason", length=500)
    private String failureReason;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Document() {}

    public Document(
            String fileName,
            String contentType,
            long fileSize
    ) {
        this.fileName = fileName;
        this.contentType = contentType;
        this.fileSize = fileSize;
        this.status = DocumentStatus.UPLOADED;
        this.chunkCount = 0;
        this.storedChunks = 0;
    }

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public void markProcessing() {
        if(status != DocumentStatus.UPLOADED) {
            throw new IllegalStateException("Only uploaded documents can start processing");
        }

        this.status = DocumentStatus.PROCESSING;
    }

    public void setChunkCount(int chunkCount) {
        requireProcessing();

        if(chunkCount <= 0 || chunkCount < storedChunks) {
            throw new IllegalArgumentException("Invalid chunk count");
        }

        this.chunkCount = chunkCount;
    }

    public void incrementStoredChunks() {
        requireProcessing();

        if(storedChunks >= chunkCount){
            throw new IllegalStateException("Stored chunks cannot exceed total chunks");
        }

        this.storedChunks++;
    }

    public void markCompleted() {
        requireProcessing();

        if(chunkCount == 0 || storedChunks != chunkCount) {
            throw new IllegalStateException("Not all document chunks have been stored");
        }

        this.status = DocumentStatus.COMPLETED;
        this.failureReason = null;
    }

    public void markFailed(String failureReason) {
        requireProcessing();

        this.status = DocumentStatus.FAILED;
        this.failureReason = failureReason;
    }

    public void markDeleting() {
        if(status == DocumentStatus.DELETING){
            return;
        }

        if(status != DocumentStatus.COMPLETED && status != DocumentStatus.FAILED){
            throw new IllegalStateException("Document cannot be deleted in status: " + status);
        }

        this.status = DocumentStatus.DELETING;
    }

    public void requireProcessing() {
        if(status != DocumentStatus.PROCESSING) {
            throw new IllegalStateException("Document is not being processed");
        }
    }

    public UUID getId() {
        return id;
    }

    public String getFileName() {
        return fileName;
    }

    public String getContentType() {
        return contentType;
    }

    public long getFileSize() {
        return fileSize;
    }

    public DocumentStatus getStatus() {
        return status;
    }

    public int getChunkCount() {
        return chunkCount;
    }

    public int getStoredChunks() {
        return storedChunks;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
