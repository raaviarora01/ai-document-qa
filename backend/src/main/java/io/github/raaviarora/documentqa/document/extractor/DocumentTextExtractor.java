package io.github.raaviarora.documentqa.document.extractor;

import io.github.raaviarora.documentqa.document.model.DocumentPage;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface DocumentTextExtractor {

    List<DocumentPage> extractPages(MultipartFile file);
}
