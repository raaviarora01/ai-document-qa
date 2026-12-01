package io.github.raaviarora.documentqa.document.repository;

import io.github.raaviarora.documentqa.common.dto.PageResponse;
import io.github.raaviarora.documentqa.document.entity.Document;
import io.github.raaviarora.documentqa.document.entity.DocumentStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DocumentRepository extends JpaRepository<Document, UUID> {

    Page<Document> findByStatus(DocumentStatus status, Pageable pageable);
}
