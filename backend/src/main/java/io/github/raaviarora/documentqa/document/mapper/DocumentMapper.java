package io.github.raaviarora.documentqa.document.mapper;

import io.github.raaviarora.documentqa.document.dto.DocumentResponse;
import io.github.raaviarora.documentqa.document.entity.Document;
import org.springframework.stereotype.Component;

@Component
public class DocumentMapper {

    public DocumentResponse toResponse(Document document){
        return new DocumentResponse(
          document.getId(),
          document.getFileName(),
          document.getContentType(),
          document.getFileSize(),
          document.getStatus(),
          document.getChunkCount(),
          document.getStoredChunks(),
          document.getFailureReason(),
          document.getCreatedAt(),
          document.getCreatedAt()
        );
    }
}
