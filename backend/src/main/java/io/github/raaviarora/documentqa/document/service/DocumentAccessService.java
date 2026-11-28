package io.github.raaviarora.documentqa.document.service;

import io.github.raaviarora.documentqa.document.entity.Document;
import io.github.raaviarora.documentqa.document.entity.DocumentStatus;
import io.github.raaviarora.documentqa.document.exception.DocumentNotFoundException;
import io.github.raaviarora.documentqa.document.exception.DocumentNotReadyException;
import io.github.raaviarora.documentqa.document.repository.DocumentRepository;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class DocumentAccessService {

    private final DocumentRepository documentRepository;

    public DocumentAccessService(DocumentRepository documentRepository) {
        this.documentRepository = documentRepository;
    }

    public Document requireReadyDocument(UUID documentId){
        Document document = documentRepository
                .findById(documentId)
                .orElseThrow(() -> new DocumentNotFoundException(documentId));

        if(document.getStatus() != DocumentStatus.COMPLETED) {
            throw new DocumentNotReadyException(documentId,  document.getStatus());
        }

        return document;
    }
}
