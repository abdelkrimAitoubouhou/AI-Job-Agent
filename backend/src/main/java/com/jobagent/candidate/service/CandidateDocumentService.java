package com.jobagent.candidate.service;

import com.jobagent.candidate.entity.CandidateDocument;
import com.jobagent.candidate.entity.CandidateProfile;
import com.jobagent.candidate.entity.enums.DocumentType;
import com.jobagent.candidate.repository.CandidateDocumentRepository;
import com.jobagent.candidate.repository.CandidateProfileRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CandidateDocumentService {

    private static final long MAX_FILE_SIZE = 10 * 1024 * 1024;

    private final CandidateDocumentRepository documentRepository;
    private final CandidateProfileRepository candidateRepository;

    @Value("${app.storage.cv-directory:uploads/cv}")
    private String storageDirectory;

    @Transactional
    public CandidateDocument upload(
            Long candidateId,
            MultipartFile file,
            DocumentType documentType) {

        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "File is required");
        }

        if (file.getSize() > MAX_FILE_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Maximum file size is 10 MB");
        }

        String originalFilename = file.getOriginalFilename();

        if (originalFilename == null ||
                !originalFilename.toLowerCase().endsWith(".pdf")) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Only PDF files are allowed");
        }

        if (!"application/pdf".equalsIgnoreCase(file.getContentType())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Invalid content type");
        }

        try {
            byte[] fileBytes = file.getBytes();

            if (fileBytes.length < 5 ||
                    fileBytes[0] != '%' ||
                    fileBytes[1] != 'P' ||
                    fileBytes[2] != 'D' ||
                    fileBytes[3] != 'F' ||
                    fileBytes[4] != '-') {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Invalid PDF file");
            }

            CandidateProfile candidate = candidateRepository.findById(candidateId)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND, "Candidate not found"));

            String storageKey = UUID.randomUUID() + ".pdf";

            Path directory = Paths.get(storageDirectory)
                    .toAbsolutePath().normalize();

            Files.createDirectories(directory);

            Path destination = directory.resolve(storageKey).normalize();

            if (!destination.startsWith(directory)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Invalid file path");
            }

            Files.write(destination, fileBytes);

            try {
                CandidateDocument document = CandidateDocument.builder()
                        .candidate(candidate)
                        .originalFilename(originalFilename)
                        .storageKey(storageKey)
                        .documentType(documentType)
                        .contentType("application/pdf")
                        .fileSize(file.getSize())
                        .active(true)
                        .build();

                return documentRepository.save(document);

            } catch (RuntimeException exception) {
                Files.deleteIfExists(destination);
                throw exception;
            }

        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to store the document");
        }
    }

    @Transactional(readOnly = true)
    public List<CandidateDocument> findAll(Long candidateId) {

        if (!candidateRepository.existsById(candidateId)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Candidate not found");
        }

        return documentRepository.findAllByCandidateIdAndActiveTrue(candidateId);
    }

    @Transactional(readOnly = true)
    public Resource download(Long candidateId, Long documentId) {

        CandidateDocument document = documentRepository.findById(documentId)
                .filter(d -> d.getCandidate().getId().equals(candidateId))
                .filter(d -> Boolean.TRUE.equals(d.getActive()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Document not found"));

        Path filePath = Paths.get(storageDirectory)
                .toAbsolutePath()
                .normalize()
                .resolve(document.getStorageKey())
                .normalize();

        if (!filePath.startsWith(Paths.get(storageDirectory)
                .toAbsolutePath().normalize()) ||
                !Files.exists(filePath)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Stored file not found");
        }

        return new FileSystemResource(filePath);
    }


    @Transactional(readOnly = true)
    public Path getStoredFilePath(Long candidateId, Long documentId) {

        CandidateDocument document = documentRepository.findById(documentId)
                .filter(d -> d.getCandidate().getId().equals(candidateId))
                .filter(d -> Boolean.TRUE.equals(d.getActive()))
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Document not found"));

        Path directory = Paths.get(storageDirectory)
                .toAbsolutePath().normalize();

        Path filePath = directory.resolve(document.getStorageKey()).normalize();

        if (!filePath.startsWith(directory) || !Files.isRegularFile(filePath)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Stored file not found");
        }

        return filePath;
    }

}
