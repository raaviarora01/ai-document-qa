package io.github.raaviarora.documentqa.document.service;

import io.github.raaviarora.documentqa.document.chunk.DocumentChunk;
import io.github.raaviarora.documentqa.document.chunk.TextChunker;
import io.github.raaviarora.documentqa.document.dto.DocumentUploadResponse;
import io.github.raaviarora.documentqa.document.entity.Document;
import io.github.raaviarora.documentqa.document.exception.InvalidDocumentException;
import io.github.raaviarora.documentqa.document.extractor.DocumentTextExtractor;
import io.github.raaviarora.documentqa.document.model.DocumentPage;
import io.github.raaviarora.documentqa.document.repository.DocumentRepository;
import io.github.raaviarora.documentqa.embedding.service.EmbeddingService;
import io.github.raaviarora.documentqa.vector.service.QdrantVectorStore;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Slf4j
@Service
public class DocumentService {

    private static final long MAX_FILE_SIZE = 10L * 1024 * 1024;

    private final DocumentTextExtractor documentTextExtractor;
    private final EmbeddingService embeddingService;
    private final QdrantVectorStore qdrantVectorStore;
    private final TextChunker textChunker;
    private final DocumentRepository documentRepository;

    public DocumentService(
            DocumentTextExtractor documentTextExtractor, EmbeddingService embeddingService, QdrantVectorStore qdrantVectorStore,
            TextChunker textChunker, DocumentRepository documentRepository
    ){
        this.documentTextExtractor = documentTextExtractor;
        this.embeddingService = embeddingService;
        this.qdrantVectorStore = qdrantVectorStore;
        this.textChunker = textChunker;
        this.documentRepository = documentRepository;
    }

    public DocumentUploadResponse uploadDocument(MultipartFile file){
        // 1. Validate file using validation logic
        validateFile(file);

        // 2. Create and persist document metadata;
        Document document = new Document(
                file.getOriginalFilename(),
                file.getContentType(),
                file.getSize()
        );

        document = documentRepository.save(document);

        UUID documentId = document.getId();

        // 3. Mark the document as processing
        document.markProcessing();
        document = documentRepository.save(document);

        log.info("Started processing document: {}", documentId);

        try {

            // 4. Extract page-aware text: Extract pages instead of one combined string
            List<DocumentPage> pages = documentTextExtractor.extractPages(file);

            // 5. Generate Chunk while preserving page numbers
            List<DocumentChunk> chunks = textChunker.chunkPages(pages);

            if (chunks.isEmpty()) {
                throw new InvalidDocumentException("Document has no processable text");
            }

            document.setChunkCount(chunks.size());

            // 6. Generate embeddings and store each chunk
            for (DocumentChunk chunk : chunks) {

                // 1. Generate the vector
                List<Float> embedding = embeddingService.embedDocument(chunk.text());

                // 2. Store vector + text + metadata
                qdrantVectorStore.saveChunk(documentId, chunk.index(), chunk.pageNumber(), chunk.text(), embedding);

                document.incrementStoredChunks();
            }

            // 7. Mark document as completed
            document.markCompleted();
        } catch (RuntimeException e) {
            log.error("Failed to process document: {}", documentId, e);

            try{
                document.markFailed("Document processing failed");
                documentRepository.save(document);
            } catch (RuntimeException persistenceException) {
                e.addSuppressed(persistenceException);
                log.error("Failed to persist failure status for document: {}", documentId, persistenceException);
            }

            throw e;
        }

        // 8. Persist final document metadata
        document = documentRepository.save(document);

        log.info("Completed document: {}, stored chunks: {}", documentId, document.getStoredChunks());

        // 9. Return the response DTO
        return new DocumentUploadResponse(
                documentId.toString(),
                document.getFileName(),
                document.getChunkCount(),
                document.getStoredChunks(),
                "Document uploaded and processed successfully"
        );
    }

    private void validateFile(MultipartFile file) {
        if(file == null || file.isEmpty()){
            throw new InvalidDocumentException("File must not be empty");
        }

        if(!"application/pdf".equalsIgnoreCase(file.getContentType())){
            throw new InvalidDocumentException("Only pdf files are supported");
        }

        if(file.getSize() > MAX_FILE_SIZE){
            throw new InvalidDocumentException("File size must not exceed 10 MB");
        }

        String fileName = file.getOriginalFilename();

        if (fileName == null || fileName.isBlank()) {
            throw new InvalidDocumentException(
                    "File name must not be empty"
            );
        }

        if (fileName.length() > 255) {
            throw new InvalidDocumentException(
                    "File name must not exceed 255 characters"
            );
        }
    }
}
