package com.careerfit.controller;

import com.careerfit.dto.job.JobRequest;
import com.careerfit.dto.job.JobResponse;
import com.careerfit.entity.EmploymentType;
import com.careerfit.entity.ExperienceLevel;
import com.careerfit.security.UserPrincipal;
import com.careerfit.service.JobService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/jobs")
public class JobController {

    private final JobService jobService;

    public JobController(JobService jobService) {
        this.jobService = jobService;
    }

    @GetMapping
    public ResponseEntity<List<JobResponse>> listPublicJobs(
        @RequestParam(required = false) String keyword,
        @RequestParam(required = false) ExperienceLevel experienceLevel,
        @RequestParam(required = false) EmploymentType employmentType
    ) {
        return ResponseEntity.ok(jobService.listJobs(keyword, experienceLevel, employmentType, true));
    }

    @GetMapping("/{id}")
    public ResponseEntity<JobResponse> getPublicJob(@PathVariable Long id) {
        return ResponseEntity.ok(jobService.getJob(id, false));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<JobResponse> createJob(
        @AuthenticationPrincipal UserPrincipal principal,
        @Valid @RequestBody JobRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(jobService.createJob(principal.getId(), request));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<JobResponse> updateJob(
        @PathVariable Long id,
        @Valid @RequestBody JobRequest request
    ) {
        return ResponseEntity.ok(jobService.updateJob(id, request));
    }

    @PatchMapping("/{id}/status")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<JobResponse> updateJobStatus(
        @PathVariable Long id,
        @RequestParam boolean active
    ) {
        return ResponseEntity.ok(jobService.setJobActive(id, active));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Void> deleteJob(@PathVariable Long id) {
        jobService.deleteJob(id);
        return ResponseEntity.noContent().build();
    }
}
