package io.github.raaviarora.documentqa.embedding.config;

import com.google.genai.Client;
import org.checkerframework.checker.units.qual.C;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GeminiConfig {

    @Bean(destroyMethod = "close")
    public Client geminiClient(){
        return new Client();
    }
}
