
package com.jobagent.candidate.controller;

import com.jobagent.candidate.dto.CandidateDocumentResponse;
import com.jobagent.candidate.entity.CandidateDocument;
import com.jobagent.candidate.entity.enums.DocumentType;
import com.jobagent.candidate.service.CandidateDocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/candidates/{candidateId}/documents")
@RequiredArgsConstructor
public class CandidateDocumentController {

    private final CandidateDocumentService documentService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CandidateDocumentResponse> upload(
            @PathVariable Long candidateId,
            @RequestParam("file") MultipartFile file,
            @RequestParam(defaultValue = "CV") DocumentType documentType) {

        CandidateDocument document = documentService.upload(
                candidateId, file, documentType);

        return ResponseEntity.status(201)
                .body(CandidateDocumentResponse.from(document));
    }

    @GetMapping
    public ResponseEntity<List<CandidateDocumentResponse>> findAll(
            @PathVariable Long candidateId) {

        List<CandidateDocumentResponse> documents =
                documentService.findAll(candidateId)
                        .stream()
                        .map(CandidateDocumentResponse::from)
                        .toList();

        return ResponseEntity.ok(documents);
    }

    @GetMapping("/{documentId}/download")
    public ResponseEntity<Resource> download(
            @PathVariable Long candidateId,
            @PathVariable Long documentId) {

        Resource resource = documentService.download(candidateId, documentId);

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment()
                                .filename(resource.getFilename(),
                                        StandardCharsets.UTF_8)
                                .build()
                                .toString())
                .body(resource);
    }
}
