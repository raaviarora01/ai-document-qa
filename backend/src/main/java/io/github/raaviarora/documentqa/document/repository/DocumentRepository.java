package io.github.raaviarora.documentqa.document.repository;

import io.github.raaviarora.documentqa.document.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface DocumentRepository extends JpaRepository<Document, UUID> {

}
