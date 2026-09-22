package io.github.raaviarora.documentqa.document.chunk;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class TextChunker {

    public static final int CHUNK_SIZE = 1000;
    public static final int CHUNK_OVERLAP = 150;

    public List<DocumentChunk> chunk(String text){

        List<DocumentChunk> chunks = new ArrayList<>();

        if(text == null || text.isBlank()){
            return chunks;
        }

        int start = 0;
        int index = 0;

        while(start < text.length()){
            int end = Math.min(start + CHUNK_SIZE, text.length());

            String chunkText = text.substring(start, end);

            if(!chunkText.isBlank()){
                chunks.add(new DocumentChunk(index++, chunkText));
            }

            if(end == text.length()){
                break;
            }

            start = end - CHUNK_OVERLAP;
        }

        return chunks;
    }
}
