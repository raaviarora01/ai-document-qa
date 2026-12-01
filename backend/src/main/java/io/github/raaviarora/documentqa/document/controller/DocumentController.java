package io.github.raaviarora.documentqa.document.controller;

import io.github.raaviarora.documentqa.common.dto.PageResponse;
import io.github.raaviarora.documentqa.document.dto.DocumentResponse;
import io.github.raaviarora.documentqa.document.dto.DocumentUploadResponse;
import io.github.raaviarora.documentqa.document.entity.DocumentStatus;
import io.github.raaviarora.documentqa.document.service.DocumentManagementService;
import io.github.raaviarora.documentqa.document.service.DocumentService;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/documents")
public class DocumentController {

    private final DocumentService documentService;
    private final DocumentManagementService documentManagementService;

    public DocumentController(DocumentService documentService, DocumentManagementService documentManagementService) {
        this.documentService = documentService;
        this.documentManagementService = documentManagementService;
    }

    @PostMapping
    public ResponseEntity<DocumentUploadResponse> uploadDocument(@RequestParam("file") MultipartFile file){
        DocumentUploadResponse response = documentService.uploadDocument(file);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/{documentId}")
    public ResponseEntity<DocumentResponse> getDocument(@PathVariable UUID documentId){
        DocumentResponse response = documentManagementService.getDocument(documentId);

        return ResponseEntity.ok(response);
    }

    @GetMapping("/getAllDocuments")
    public ResponseEntity<PageResponse<DocumentResponse>> getAllDocuments(
            @RequestParam(defaultValue = "0")
            int page,
            @RequestParam(defaultValue = "10")
            int size,
            @RequestParam(required = false)
            DocumentStatus status,
            @RequestParam(defaultValue = "createdAt")
            String sortBy,
            @RequestParam(defaultValue = "DESC")
            Sort.Direction direction
    ){
        PageResponse<DocumentResponse> response = documentManagementService.getDocuments(
                page, size, status, sortBy, direction);

        return ResponseEntity.ok(response);
    }

    @DeleteMapping("/{documentId}")
    public ResponseEntity<Void> deleteDocument(@PathVariable UUID documentId){
        documentManagementService.deleteDocument(documentId);

        return ResponseEntity.noContent().build();
    }
}
