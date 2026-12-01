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
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
public class DocumentManagementService {

    private static final int MAX_PAGE_SIZE = 100;

    private static final Set<String> ALLOWED_SORT_FIELDS =
            Set.of(
                    "createdAt",
                    "updatedAt",
                    "fileName",
                    "fileSize",
                    "status"
            );

    private final DocumentRepository documentRepository;
    private final DocumentMapper documentMapper;
    private final QdrantVectorStore qdrantVectorStore;

    public DocumentManagementService(DocumentRepository documentRepository, DocumentMapper documentMapper, QdrantVectorStore qdrantVectorStore) {
        this.documentRepository = documentRepository;
        this.documentMapper = documentMapper;
        this.qdrantVectorStore = qdrantVectorStore;
    }

    @Transactional(readOnly = true)
    public DocumentResponse getDocument(UUID documentId){
            Document document = findDocument(documentId);
            return documentMapper.toResponse(document);
    }

    @Transactional(readOnly = true)
    public PageResponse<DocumentResponse> getDocuments(
            int page,
            int size,
            DocumentStatus status,
            String sortBy,
            Sort.Direction direction
    ) {
        validatePagination(page, size, sortBy);

        Sort sort = Sort.by(direction, sortBy)
                .and(Sort.by(Sort.Direction.ASC, "id"));

        Pageable pageable = PageRequest.of(page, size, sort);

        Page<Document> documents;

        if(status == null){
            documents = documentRepository.findAll(pageable);
        } else {
            documents = documentRepository.findByStatus(status, pageable);
        }

        Page<DocumentResponse> responsePage =
                documents.map(documentMapper::toResponse);

        return PageResponse.from(responsePage);
    }

    public void deleteDocument(UUID documentId){
        Document document = findDocument(documentId);

        if(document.getStatus() == DocumentStatus.UPLOADED || document.getStatus() == DocumentStatus.PROCESSING){
            throw new DocumentNotReadyException(documentId, document.getStatus());
        }

        try{
            if(document.getStatus() != DocumentStatus.DELETING){
                document.markDeleting();
                document = documentRepository.save(document);
            }

            log.info("Started deleting document: {}", documentId);

            qdrantVectorStore.deleteByDocumentId(documentId);
            documentRepository.delete(document);

            log.info("Successfully deleted document: {}", documentId);
        } catch (RuntimeException e) {
            log.error("Failed to delete document: {}", documentId, e);

            throw new DocumentDeletionException(documentId, e);
        }
    }

    private void validatePagination(int page, int size, String sortBy) {
        if(page < 0) {
            throw new IllegalArgumentException("Page number must not be negative");
        }

        if(size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Page size must be between 1 and 100");
        }

        if(!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new IllegalArgumentException("Unsupported sort field: " + sortBy);
        }
    }

    private Document findDocument(UUID documentId) {
        return  documentRepository.findById(documentId)
                .orElseThrow(() -> new DocumentNotFoundException(documentId));
    }
}
