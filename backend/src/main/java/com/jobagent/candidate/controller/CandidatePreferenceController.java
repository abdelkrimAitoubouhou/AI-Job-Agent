package com.jobagent.candidate.controller;

import com.jobagent.candidate.dto.CandidatePreferenceRequest;
import com.jobagent.candidate.dto.CandidatePreferenceResponse;
import com.jobagent.candidate.service.CandidatePreferenceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/candidates/{candidateId}/preferences")
@RequiredArgsConstructor
public class CandidatePreferenceController {

    private final CandidatePreferenceService service;

    @PutMapping
    public ResponseEntity<CandidatePreferenceResponse> save(
            @PathVariable Long candidateId,
            @Valid @RequestBody CandidatePreferenceRequest request) {
        return ResponseEntity.ok(service.save(candidateId, request));
    }

    @GetMapping
    public ResponseEntity<CandidatePreferenceResponse> get(
            @PathVariable Long candidateId) {
        return ResponseEntity.ok(service.getByCandidateId(candidateId));
    }
}
