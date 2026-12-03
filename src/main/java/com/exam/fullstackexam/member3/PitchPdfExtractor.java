package com.exam.fullstackexam.member3;

import java.io.IOException;
import java.util.Map;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class PitchPdfExtractor {
    private static final long MAX_BYTES = 10L * 1024 * 1024;

    public Map<String, Object> extract(MultipartFile file) throws IOException {
        if (file.isEmpty() || file.getSize() > MAX_BYTES) {
            throw new IllegalArgumentException("PDF must be between 1 byte and 10 MB");
        }
        byte[] bytes = file.getBytes();
        if (bytes.length < 5 || bytes[0] != '%' || bytes[1] != 'P' || bytes[2] != 'D'
                || bytes[3] != 'F' || bytes[4] != '-') {
            throw new IllegalArgumentException("Upload a valid PDF file");
        }
        try (var document = Loader.loadPDF(bytes)) {
            if (document.getNumberOfPages() > 25) {
                throw new IllegalArgumentException("PDF must have at most 25 pages");
            }
            String text = new PDFTextStripper().getText(document).trim();
            if (text.isBlank()) {
                throw new IllegalArgumentException("PDF has no extractable text");
            }
            return Map.of("text", text, "pages", document.getNumberOfPages());
        }
    }
}

