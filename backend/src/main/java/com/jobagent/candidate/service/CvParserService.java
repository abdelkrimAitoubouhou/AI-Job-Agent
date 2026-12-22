
package com.jobagent.candidate.service;

import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Path;

@Service
@RequiredArgsConstructor
public class CvParserService {

    private final CandidateDocumentService documentService;

    public String extractText(Long candidateId, Long documentId) {

        // Retrieve the stored PDF file
        Path filePath = documentService.getStoredFilePath(
                candidateId, documentId
        );

        try (PDDocument document = Loader.loadPDF(filePath.toFile())) {

            if (document.isEncrypted()) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Encrypted PDF files are not supported"
                );
            }

            PDFTextStripper stripper = new PDFTextStripper();

            String extractedText = stripper.getText(document).trim();

            if (extractedText.isBlank()) {
                throw new ResponseStatusException(
                        HttpStatus.UNPROCESSABLE_ENTITY,
                        "No readable text found in this PDF"
                );
            }

            return extractedText;

        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unable to read PDF file"
            );
        }
    }
}
