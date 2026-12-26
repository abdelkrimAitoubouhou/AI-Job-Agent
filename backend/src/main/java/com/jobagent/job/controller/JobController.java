package com.jobagent.job.controller;

import com.jobagent.job.dto.JobRequest;
import com.jobagent.job.dto.JobResponse;
import com.jobagent.job.entity.enums.JobStatus;
import com.jobagent.job.entity.enums.JobType;
import com.jobagent.job.entity.enums.WorkMode;
import com.jobagent.job.service.JobService;
import com.jobagent.jobcollection.dto.JobImportRequest;
import com.jobagent.jobcollection.dto.JobImportResponse;
import com.jobagent.jobcollection.service.ManualJobImportService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Set;

@RestController
@RequestMapping("/api/jobs")
@RequiredArgsConstructor
public class JobController {

    private final JobService jobService;
    private final ManualJobImportService manualJobImportService;

    @PostMapping("/import")
    public ResponseEntity<JobImportResponse> importUrl(@Valid @RequestBody JobImportRequest request) {
        JobImportResponse response = manualJobImportService.importUrl(request);
        return ResponseEntity.status(response.created() ? HttpStatus.CREATED : HttpStatus.OK).body(response);
    }

    @PostMapping
    public ResponseEntity<JobResponse> create(@Valid @RequestBody JobRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(jobService.create(request));
    }

    @GetMapping
    public ResponseEntity<Page<JobResponse>> getAll(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(defaultValue = "createdAt") String sortBy,
        @RequestParam(defaultValue = "desc") String direction
    ) {
        return ResponseEntity.ok(jobService.getAll(page, size, sortBy, direction));
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobResponse> getById(@PathVariable Long id) {
        return ResponseEntity.ok(jobService.getById(id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<JobResponse> update(
        @PathVariable Long id,
        @Valid @RequestBody JobRequest request
    ) {
        return ResponseEntity.ok(jobService.update(id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        jobService.delete(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/search")
    public ResponseEntity<Page<JobResponse>> search(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) Long companyId,
        @RequestParam(required = false) String location,
        @RequestParam(required = false) JobType jobType,
        @RequestParam(required = false) Set<JobType> jobTypes,
        @RequestParam(required = false) WorkMode workMode,
        @RequestParam(required = false) JobStatus status,
        @RequestParam(required = false) BigDecimal salaryMin,
        @RequestParam(required = false) BigDecimal salaryMax,
        @RequestParam(required = false) String salaryCurrency,
        @RequestParam(required = false) LocalDate publishedAfter,
        @RequestParam(required = false) LocalDate publishedBefore,
        @RequestParam(required = false) String skill,
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "10") int size,
        @RequestParam(defaultValue = "publishedAt") String sortBy,
        @RequestParam(defaultValue = "desc") String direction
    ) {
        return ResponseEntity.ok(jobService.search(
            q, companyId, location, jobType, jobTypes, workMode, status,
            salaryMin, salaryMax, salaryCurrency, publishedAfter, publishedBefore, skill,
            page, size, sortBy, direction
        ));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<JobResponse> updateStatus(
        @PathVariable Long id,
        @RequestParam JobStatus status
    ) {
        return ResponseEntity.ok(jobService.changeStatus(id, status));
    }
}
