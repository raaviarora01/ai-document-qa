package io.github.raaviarora.documentqa.document.extractor;

import io.github.raaviarora.documentqa.document.exception.InvalidDocumentException;
import io.github.raaviarora.documentqa.document.model.DocumentPage;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

@Component
public class PdfTextExtractor implements DocumentTextExtractor{

    @Override
    public List<DocumentPage> extractPages(MultipartFile file) {
        try(PDDocument document = Loader.loadPDF(file.getBytes())) {
            PDFTextStripper textStripper = new PDFTextStripper();

            List<DocumentPage> pages = new ArrayList<>();

            for(int page = 1; page<=document.getNumberOfPages(); page++){
                textStripper.setStartPage(page);
                textStripper.setEndPage(page);
                String extractedText = textStripper.getText(document);
                pages.add(new DocumentPage(page, extractedText));
            }

            return pages;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to extract PDF pages", e);
        }
    }
}
