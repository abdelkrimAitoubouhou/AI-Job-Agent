package com.jobagent.candidate.controller;

import com.jobagent.candidate.dto.CandidateProfileRequest;
import com.jobagent.candidate.dto.CandidateProfileResponse;
import com.jobagent.candidate.dto.CandidateJobMatchResponse;
import com.jobagent.candidate.service.CandidateJobMatchService;
import com.jobagent.candidate.service.CandidateProfileService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/candidates")
@RequiredArgsConstructor
public class CandidateProfileController {

    private final CandidateProfileService service;
    private final CandidateJobMatchService matchService;

    @GetMapping("/{candidateId}/matches")
    public ResponseEntity<Page<CandidateJobMatchResponse>> getMatches(
        @PathVariable Long candidateId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(defaultValue = "false") boolean includeBelowThreshold
    ) {
        return ResponseEntity.ok(
            matchService.findMatches(candidateId, page, size, includeBelowThreshold)
        );
    }

    @PostMapping
    public ResponseEntity<CandidateProfileResponse> create(
            @Valid @RequestBody CandidateProfileRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(request));
    }

    @GetMapping("/{id}")
    public ResponseEntity<CandidateProfileResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(service.getById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<CandidateProfileResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody CandidateProfileRequest request) {
        return ResponseEntity.ok(service.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
