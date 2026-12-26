package com.jobagent.application.controller;

import com.jobagent.application.dto.ApplicationDraftGenerationRequest;
import com.jobagent.application.dto.ApplicationDraftRegenerationRequest;
import com.jobagent.application.dto.ApplicationDraftResponse;
import com.jobagent.application.dto.ApplicationDraftUpdateRequest;
import com.jobagent.application.service.ApplicationDraftService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/candidates/{candidateId}/applications")
@RequiredArgsConstructor
public class ApplicationDraftController {

    private final ApplicationDraftService service;

    @PostMapping
    public ResponseEntity<ApplicationDraftResponse> create(
        @PathVariable Long candidateId,
        @Valid @RequestBody ApplicationDraftGenerationRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(candidateId, request));
    }

    @GetMapping
    public ResponseEntity<Page<ApplicationDraftResponse>> findAll(
        @PathVariable Long candidateId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(service.findAll(candidateId, page, size));
    }

    @GetMapping("/{draftId}")
    public ResponseEntity<ApplicationDraftResponse> findById(
        @PathVariable Long candidateId, @PathVariable Long draftId
    ) {
        return ResponseEntity.ok(service.findById(candidateId, draftId));
    }

    @PutMapping("/{draftId}")
    public ResponseEntity<ApplicationDraftResponse> update(
        @PathVariable Long candidateId,
        @PathVariable Long draftId,
        @Valid @RequestBody ApplicationDraftUpdateRequest request
    ) {
        return ResponseEntity.ok(service.update(candidateId, draftId, request));
    }

    @PostMapping("/{draftId}/regenerate")
    public ResponseEntity<ApplicationDraftResponse> regenerate(
        @PathVariable Long candidateId,
        @PathVariable Long draftId,
        @Valid @RequestBody(required = false) ApplicationDraftRegenerationRequest request
    ) {
        String language = request == null ? null : request.language();
        return ResponseEntity.ok(service.regenerate(candidateId, draftId, language));
    }
}
