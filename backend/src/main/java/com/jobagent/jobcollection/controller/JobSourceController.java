package com.jobagent.jobcollection.controller;

import com.jobagent.jobcollection.dto.*;
import com.jobagent.jobcollection.service.JobSourceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController @RequestMapping("/api/job-sources") @RequiredArgsConstructor
public class JobSourceController {
    private final JobSourceService service;
    @PostMapping public ResponseEntity<JobSourceResponse> create(@Valid @RequestBody JobSourceRequest r) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(r));
    }
    @GetMapping public List<JobSourceResponse> getAll() { return service.getAll(); }
    @GetMapping("/{id}") public JobSourceResponse get(@PathVariable Long id) { return service.get(id); }
    @PutMapping("/{id}") public JobSourceResponse update(@PathVariable Long id,@Valid @RequestBody JobSourceRequest r) {
        return service.update(id,r);
    }
    @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.delete(id); return ResponseEntity.noContent().build();
    }
}
