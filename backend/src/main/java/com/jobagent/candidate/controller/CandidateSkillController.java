package com.jobagent.candidate.controller;

import com.jobagent.candidate.dto.CandidateSkillRequest;
import com.jobagent.candidate.dto.CandidateSkillResponse;
import com.jobagent.candidate.service.CandidateSkillService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/candidates/{candidateId}/skills")
@RequiredArgsConstructor
public class CandidateSkillController {

    private final CandidateSkillService service;

    @PostMapping
    public ResponseEntity<CandidateSkillResponse> add(
            @PathVariable Long candidateId,
            @Valid @RequestBody CandidateSkillRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
            .body(service.add(candidateId, request));
    }

    @GetMapping
    public ResponseEntity<List<CandidateSkillResponse>> getAll(
            @PathVariable Long candidateId) {
        return ResponseEntity.ok(service.getAll(candidateId));
    }

    @DeleteMapping("/{skillId}")
    public ResponseEntity<Void> delete(
            @PathVariable Long candidateId,
            @PathVariable Long skillId) {
        service.delete(candidateId, skillId);
        return ResponseEntity.noContent().build();
    }
}
