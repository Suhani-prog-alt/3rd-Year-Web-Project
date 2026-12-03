package com.venturearena.backend.validation;

import com.venturearena.backend.exception.BusinessValidationException;
import org.springframework.web.multipart.MultipartFile;

import java.util.Locale;

public final class FileValidationUtil {

    private static final long MAX_PDF_BYTES = 15L * 1024L * 1024L;

    private FileValidationUtil() {
    }

    public static void validatePdfUpload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessValidationException("Uploaded PDF file is empty or missing");
        }
        if (file.getSize() > MAX_PDF_BYTES) {
            throw new BusinessValidationException("PDF file size must not exceed 15 MB");
        }
        String originalFilename = file.getOriginalFilename();
        String contentType = file.getContentType();
        boolean validExtension = originalFilename != null
                && originalFilename.toLowerCase(Locale.ROOT).endsWith(".pdf");
        boolean validMime = contentType == null
                || "application/pdf".equalsIgnoreCase(contentType)
                || "application/octet-stream".equalsIgnoreCase(contentType);

        if (!validExtension && !"application/pdf".equalsIgnoreCase(contentType)) {
            throw new BusinessValidationException("Only PDF (.pdf) files are accepted");
        }
        if (!validMime) {
            throw new BusinessValidationException("Invalid file content type: expected application/pdf");
        }
    }

    public static void validatePdfMagicBytes(byte[] bytes) {
        if (bytes == null || bytes.length < 5
                || bytes[0] != '%' || bytes[1] != 'P' || bytes[2] != 'D'
                || bytes[3] != 'F' || bytes[4] != '-') {
            throw new BusinessValidationException("Uploaded file is not a valid PDF document");
        }
    }
}
