package com.jobagent.application.controller;

import com.jobagent.application.dto.*;
import com.jobagent.application.entity.JobApplicationStatus;
import com.jobagent.application.service.JobApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/candidates/{candidateId}/job-applications")
@RequiredArgsConstructor
public class JobApplicationController {

    private final JobApplicationService service;

    @PostMapping
    public ResponseEntity<JobApplicationResponse> create(
        @PathVariable Long candidateId,
        @Valid @RequestBody JobApplicationCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(candidateId, request));
    }

    @GetMapping("/dashboard")
    public ResponseEntity<JobApplicationDashboardResponse> dashboard(
        @PathVariable Long candidateId
    ) {
        return ResponseEntity.ok(service.dashboard(candidateId));
    }

    @GetMapping
    public ResponseEntity<Page<JobApplicationResponse>> findAll(
        @PathVariable Long candidateId,
        @RequestParam(required = false) JobApplicationStatus status,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(service.findAll(candidateId, status, page, size));
    }

    @GetMapping("/reminders/due")
    public ResponseEntity<Page<JobApplicationResponse>> dueReminders(
        @PathVariable Long candidateId,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(service.findDueReminders(candidateId, page, size));
    }

    @GetMapping("/{applicationId}")
    public ResponseEntity<JobApplicationResponse> findById(
        @PathVariable Long candidateId, @PathVariable Long applicationId
    ) {
        return ResponseEntity.ok(service.findById(candidateId, applicationId));
    }

    @GetMapping("/{applicationId}/history")
    public ResponseEntity<List<JobApplicationHistoryResponse>> history(
        @PathVariable Long candidateId, @PathVariable Long applicationId
    ) {
        return ResponseEntity.ok(service.findHistory(candidateId, applicationId));
    }

    @PutMapping("/{applicationId}")
    public ResponseEntity<JobApplicationResponse> update(
        @PathVariable Long candidateId,
        @PathVariable Long applicationId,
        @Valid @RequestBody JobApplicationUpdateRequest request
    ) {
        return ResponseEntity.ok(service.update(candidateId, applicationId, request));
    }

    @PatchMapping("/{applicationId}/status")
    public ResponseEntity<JobApplicationResponse> changeStatus(
        @PathVariable Long candidateId,
        @PathVariable Long applicationId,
        @Valid @RequestBody JobApplicationStatusRequest request
    ) {
        return ResponseEntity.ok(service.changeStatus(candidateId, applicationId, request));
    }

    @PostMapping("/{applicationId}/confirm-submission")
    public ResponseEntity<JobApplicationResponse> confirmSubmission(
        @PathVariable Long candidateId,
        @PathVariable Long applicationId,
        @Valid @RequestBody SubmissionConfirmationRequest request
    ) {
        return ResponseEntity.ok(service.confirmSubmission(candidateId, applicationId, request));
    }
}
