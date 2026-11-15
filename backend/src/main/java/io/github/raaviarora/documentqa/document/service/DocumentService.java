package io.github.raaviarora.documentqa.document.service;

import io.github.raaviarora.documentqa.document.chunk.DocumentChunk;
import io.github.raaviarora.documentqa.document.chunk.TextChunker;
import io.github.raaviarora.documentqa.document.dto.DocumentUploadResponse;
import io.github.raaviarora.documentqa.document.extractor.DocumentTextExtractor;
import io.github.raaviarora.documentqa.document.processor.TextCleaner;
import io.github.raaviarora.documentqa.embedding.service.EmbeddingService;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
public class DocumentService {

    private final DocumentTextExtractor documentTextExtractor;
    private final EmbeddingService embeddingService;
    private final TextCleaner textCleaner;
    private final TextChunker textChunker;

    public DocumentService(
            DocumentTextExtractor documentTextExtractor, EmbeddingService embeddingService,
            TextCleaner textCleaner,
            TextChunker textChunker
    ){
        this.documentTextExtractor = documentTextExtractor;
        this.embeddingService = embeddingService;
        this.textCleaner = textCleaner;
        this.textChunker = textChunker;
    }

    public DocumentUploadResponse uploadDocument(MultipartFile file){
        validateFile(file);

        String extractedText = documentTextExtractor.extractText(file);

        String cleanedText = textCleaner.clean(extractedText);

        List<DocumentChunk> chunks = textChunker.chunk(cleanedText);

        List<Float> embedding = embeddingService.embedDocument(
                chunks.get(0).text()
        );

        return new DocumentUploadResponse(
                file.getOriginalFilename(),
                file.getSize(),
                file.getContentType(),
                cleanedText.length(),
                chunks.size(),
                embedding.size(),
                "Document processed and embedding generated successfully"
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
