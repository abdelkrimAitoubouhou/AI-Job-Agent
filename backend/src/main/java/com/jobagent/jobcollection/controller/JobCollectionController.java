package com.jobagent.jobcollection.controller;
import com.jobagent.jobcollection.dto.*;
import com.jobagent.jobcollection.service.JobCollectionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/job-collections") @RequiredArgsConstructor
public class JobCollectionController {
    private final JobCollectionService service;
    @PostMapping("/{sourceId}/fetch")
    public ResponseEntity<JobFetchResult> fetch(@PathVariable Long sourceId) {
        return ResponseEntity.ok(service.fetchSource(sourceId));
    }
    @GetMapping("/{sourceId}/history")
    public List<JobFetchHistoryResponse> history(@PathVariable Long sourceId) {
        return service.history(sourceId);
    }
}
