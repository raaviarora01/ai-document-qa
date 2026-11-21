package io.github.raaviarora.documentqa.document.chunk;

public record DocumentChunk(
        int index,
        int pageNumber,
        String text) {}
