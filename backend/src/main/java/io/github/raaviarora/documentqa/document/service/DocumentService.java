package io.github.raaviarora.documentqa.document.service;

import io.github.raaviarora.documentqa.document.chunk.DocumentChunk;
import io.github.raaviarora.documentqa.document.chunk.TextChunker;
import io.github.raaviarora.documentqa.document.dto.DocumentUploadResponse;
import io.github.raaviarora.documentqa.document.exception.InvalidDocumentException;
import io.github.raaviarora.documentqa.document.extractor.DocumentTextExtractor;
import io.github.raaviarora.documentqa.document.processor.TextCleaner;
import io.github.raaviarora.documentqa.embedding.service.EmbeddingService;
import io.github.raaviarora.documentqa.vector.service.QdrantVectorStore;
import io.qdrant.client.QdrantClient;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.UUID;

@Service
public class DocumentService {

    private final DocumentTextExtractor documentTextExtractor;
    private final EmbeddingService embeddingService;
    private final QdrantVectorStore qdrantVectorStore;
    private final TextCleaner textCleaner;
    private final TextChunker textChunker;

    public DocumentService(
            DocumentTextExtractor documentTextExtractor, EmbeddingService embeddingService, QdrantVectorStore qdrantVectorStore,
            TextCleaner textCleaner,
            TextChunker textChunker
    ){
        this.documentTextExtractor = documentTextExtractor;
        this.embeddingService = embeddingService;
        this.qdrantVectorStore = qdrantVectorStore;
        this.textCleaner = textCleaner;
        this.textChunker = textChunker;
    }

    public DocumentUploadResponse uploadDocument(MultipartFile file){
        validateFile(file);

        String extractedText = documentTextExtractor.extractText(file);

        String cleanedText = textCleaner.clean(extractedText);

        List<DocumentChunk> chunks = textChunker.chunk(cleanedText);

        if(chunks.isEmpty()){
            throw new InvalidDocumentException("Document has no processable text");
        }

        // Temporary identifier until PostgreSQL persistance.
        UUID documentId = UUID.randomUUID();

        int storedChunks = 0;

        for(DocumentChunk chunk : chunks){

            // 1. Generate the vector
            List<Float> embedding = embeddingService.embedDocument(chunk.text());

            // 2. Store vector + text + metadata
            qdrantVectorStore.saveChunk(documentId, chunk.index(), chunk.text(), embedding);

            storedChunks++;
        }


        return new DocumentUploadResponse(
                documentId.toString(),
                file.getOriginalFilename(),
                chunks.size(),
                storedChunks,
                "Document indexed successfully"
        );
    }

    private void validateFile(MultipartFile file) {
        if(file == null || file.isEmpty()){
            throw new IllegalArgumentException("File must not be empty");
        }

        if(!"application/pdf".equalsIgnoreCase(file.getContentType())){
            throw new IllegalArgumentException("Only pdf files are supported");
        }
    }
}
