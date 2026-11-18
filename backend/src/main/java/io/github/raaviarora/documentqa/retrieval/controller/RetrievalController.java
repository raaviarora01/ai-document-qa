package io.github.raaviarora.documentqa.retrieval.controller;

import io.github.raaviarora.documentqa.retrieval.dto.SearchRequest;
import io.github.raaviarora.documentqa.retrieval.dto.SearchResponse;
import io.github.raaviarora.documentqa.retrieval.dto.SearchResult;
import io.github.raaviarora.documentqa.retrieval.service.RetrievalService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/retrieval")
public class RetrievalController {

    private final RetrievalService retrievalService;

    public RetrievalController(RetrievalService retrievalService) {
        this.retrievalService = retrievalService;
    }

    @PostMapping("/search")
    public ResponseEntity<SearchResponse> search(@Valid @RequestBody SearchRequest request) {
        return ResponseEntity.ok(retrievalService.search(request));
    }
}
