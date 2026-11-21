package io.github.raaviarora.documentqa.document.chunk;

import io.github.raaviarora.documentqa.document.model.DocumentPage;
import io.github.raaviarora.documentqa.document.processor.TextCleaner;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class TextChunkerTest {

    private TextChunker textChunker;

    @BeforeEach
    void setup() {
        TextCleaner textCleaner = new TextCleaner();
        textChunker = new TextChunker(textCleaner);
    }

    @Test
    void shouldPreserveOriginalPageNumbers() {
        List<DocumentPage> pages = List.of(
                new DocumentPage(1, "First page content"),
                new DocumentPage(2, " "),
                new DocumentPage(3, "Third page content")
        );

        List<DocumentChunk> chunks = textChunker.chunkPages(pages);

        // Blank page 2 should be skipped
        assertEquals(2, chunks.size());

        // Original page numbers must be preserved
        assertEquals(1, chunks.get(0).pageNumber());
        assertEquals(3, chunks.get(1).pageNumber());

        // Chunk indexes should remain sequential
        assertEquals(0, chunks.get(0).index());
        assertEquals(1, chunks.get(1).index());
    }

    @Test
    void shouldNotGenerateBlankChunks() {
        List<DocumentPage> pages = List.of(
                new DocumentPage(1, " "),
                new DocumentPage(2, "Valid Content"),
                new DocumentPage(3, "")
        );

        List<DocumentChunk> chunks = textChunker.chunkPages(pages);

        assertEquals(1, chunks.size());

        assertTrue(chunks.stream().noneMatch(chunk -> chunk.text().isBlank()));
    }

    @Test
    void shouldKeepChunkIndexesSequential() {
        List<DocumentPage> pages = List.of(
                new DocumentPage(1, "A".repeat(2300)),
                new DocumentPage(2, "B".repeat(1500))
        );

        List<DocumentChunk> chunks = textChunker.chunkPages(pages);

        assertTrue(chunks.size() > 2);

        for(int i=0; i<chunks.size(); i++){
            assertEquals(i, chunks.get(i).index());
        }
    }

    @Test
    void shouldRespectMaximumChunkSize() {
        List<DocumentPage> pages = List.of(
                new DocumentPage(1, "Java".repeat(1000))
        );

        List<DocumentChunk> chunks = textChunker.chunkPages(pages);

        assertFalse(chunks.isEmpty());

        for(DocumentChunk chunk : chunks){
            assertTrue(chunk.text().length() <= 1000, "Chunk exceeds maximum size");
        }
    }

    @Test
    void shouldNotMixTextFromDifferentPages(){
        List<DocumentPage> pages = List.of(
                new DocumentPage(1, "Apple".repeat(300)),
                new DocumentPage(2, "Banana".repeat(300))
        );

        List<DocumentChunk> chunks = textChunker.chunkPages(pages);

        for(DocumentChunk chunk : chunks) {
            if(chunk.pageNumber() == 1){
                assertFalse(chunk.text().contains("Banana"));
            }

            if(chunk.pageNumber() == 2){
                assertFalse(chunk.text().contains("Apple"));
            }
        }
    }

    @Test
    void shouldPreserveOverlapBetweenChunks() {
        String text = "Java".repeat(500);

        List<DocumentChunk> chunks = textChunker.chunkPages(
                List.of(new DocumentPage(1, text))
        );

        assertTrue(chunks.size() >= 2);

        String first = chunks.get(0).text();
        String second = chunks.get(1).text();

        // Check that some trailing text from the first chunk
        // is repeated near the beginning of the second.

        String overlap = first.substring(
                Math.max(0, first.length() - 100)
        );

        assertTrue(second.contains(overlap));
    }
}
