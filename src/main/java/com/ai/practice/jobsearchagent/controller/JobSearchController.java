package com.ai.practice.jobsearchagent.controller;

import com.ai.practice.jobsearchagent.dto.JobSearchResponse;
import com.ai.practice.jobsearchagent.dto.QueryRequest;
import com.ai.practice.jobsearchagent.service.JobSearchService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@CrossOrigin(origins = {"http://localhost:63342"})
@RestController
@RequestMapping("/api/v1")
public class JobSearchController {

    private final JobSearchService service;

    public JobSearchController(JobSearchService service) {
        this.service = service;
    }

    @PostMapping("/load-resume")
    public ResponseEntity<String> loadResume() {
        service.loadAvailableResume();
        return ResponseEntity.ok("Resume loaded successfully");
    }

    @PostMapping("/query")
    public ResponseEntity<JobSearchResponse> query(@RequestBody QueryRequest request) {
        if (request.query() == null || request.query().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "query is required");
        }
        return ResponseEntity.ok(service.query(request.query()));
    }
}
