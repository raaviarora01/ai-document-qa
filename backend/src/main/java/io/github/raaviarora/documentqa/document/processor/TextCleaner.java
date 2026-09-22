package io.github.raaviarora.documentqa.document.processor;

import org.springframework.stereotype.Component;

@Component
public class TextCleaner {

    public String clean(String text){
        if(text == null){
            return text;
        }

        return text
                .replace("\r\n", "\n")
                .replace("\r", "\n")
                .replace("[\\t ]+", " ")
                .replace("\\n{3,}", "\n\n")
                .trim();
    }
}
