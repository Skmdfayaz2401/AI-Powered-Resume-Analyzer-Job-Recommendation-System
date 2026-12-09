package com.careerfit.service;

import com.careerfit.exception.BadRequestException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

@Service
public class PdfTextExtractor {

    private static final long MAX_FILE_BYTES = 10L * 1024L * 1024L;

    public String extractText(MultipartFile file) {
        validatePdfUpload(file);
        try {
            byte[] bytes = file.getBytes();
            verifyPdfHeader(bytes);

            try (PDDocument document = Loader.loadPDF(bytes)) {
                if (document.isEncrypted()) {
                    throw new BadRequestException("Encrypted PDFs are not supported. Please upload an unencrypted PDF resume.");
                }
                PDFTextStripper stripper = new PDFTextStripper();
                stripper.setSortByPosition(true);
                String rawText = stripper.getText(document);
                String normalized = normalizeExtractedText(rawText);
                if (normalized.isBlank()) {
                    throw new BadRequestException(
                        "No readable text could be extracted from this PDF. Please upload a text-based PDF resume."
                    );
                }
                return normalized;
            }
        } catch (BadRequestException ex) {
            throw ex;
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read the uploaded PDF file. Please verify it is a valid PDF.");
        }
    }

    private void validatePdfUpload(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select a PDF file to upload");
        }
        if (file.getSize() > MAX_FILE_BYTES) {
            throw new BadRequestException("PDF file size must not exceed 10MB");
        }

        String filename = file.getOriginalFilename();
        String contentType = file.getContentType();
        boolean hasPdfExtension = filename != null && filename.toLowerCase(Locale.ROOT).endsWith(".pdf");
        boolean hasPdfContentType = contentType != null && contentType.toLowerCase(Locale.ROOT).contains("pdf");

        if (!hasPdfExtension && !hasPdfContentType) {
            throw new BadRequestException("Only PDF resume files are supported");
        }
    }

    private void verifyPdfHeader(byte[] bytes) {
        if (bytes.length < 4) {
            throw new BadRequestException("The uploaded file is too small to be a valid PDF");
        }
        String header = new String(bytes, 0, 4, StandardCharsets.US_ASCII);
        if (!"%PDF".equals(header)) {
            throw new BadRequestException("The uploaded file does not have a valid PDF signature");
        }
    }

    private String normalizeExtractedText(String rawText) {
        if (rawText == null) {
            return "";
        }
        return rawText
            .replace("\r\n", "\n")
            .replaceAll("[ \\t]+", " ")
            .replaceAll("\\n{3,}", "\n\n")
            .trim();
    }
}
