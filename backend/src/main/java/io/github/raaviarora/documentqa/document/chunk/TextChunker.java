package io.github.raaviarora.documentqa.document.chunk;

import io.github.raaviarora.documentqa.document.model.DocumentPage;
import io.github.raaviarora.documentqa.document.processor.TextCleaner;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class TextChunker {

    public static final int CHUNK_SIZE = 1000;
    public static final int CHUNK_OVERLAP = 150;
    private final TextCleaner textCleaner;

    public TextChunker(TextCleaner textCleaner) {
        this.textCleaner = textCleaner;
    }

    public List<DocumentChunk> chunkPages(List<DocumentPage> pages) {
        List<DocumentChunk> chunks = new ArrayList<>();
        int globalIndex = 0;

        for(DocumentPage page : pages) {

            // Clean each page separately
            String cleanedText = textCleaner.clean(page.text());

            if (cleanedText == null || cleanedText.isBlank()) {
                continue;
            }

            // Reuse the existing chunk-size and overlap algorithm
            List<String> pageChunks = splitText(cleanedText);

            for(String chunkText : pageChunks){
                chunks.add(new DocumentChunk(
                        globalIndex++,
                        page.pageNumber(),
                        chunkText
                        ));
            }
        }

        return chunks;
    }

    // Extracted chunk-splitting logic
    // Returns text chunks without metadata
    private List<String> splitText(String text){

        List<String> chunks = new ArrayList<>();

        if(text == null || text.isBlank()){
            return chunks;
        }

        int start = 0;
        int textLength = text.length();

        while(start < textLength){

            // Maximum possible end of this chunk
            int end = Math.min(start + CHUNK_SIZE, textLength);

            // Prefer a whitespace boundary instead of cutting a word in the middle.
            if(end < textLength) {
                int lastSpace = text.lastIndexOf(' ', end);

                // Avoid creating excessively short chunks.
                if(lastSpace > start + CHUNK_SIZE / 2) {
                    end = lastSpace;
                }
            }

            String chunkText = text.substring(start, end);

            if(!chunkText.isBlank()){
                chunks.add(chunkText);
            }

            if(end == text.length()){
                break;
            }

            int nextStart = end - CHUNK_OVERLAP;
            start = Math.max(start + 1, nextStart);
        }

        return chunks;
    }
}
