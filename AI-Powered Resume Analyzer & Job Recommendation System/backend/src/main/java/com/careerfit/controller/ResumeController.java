package com.careerfit.controller;

import com.careerfit.dto.resume.ResumeDetailResponse;
import com.careerfit.dto.resume.ResumeSummaryResponse;
import com.careerfit.security.UserPrincipal;
import com.careerfit.service.ResumeService;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/resumes")
public class ResumeController {

    private final ResumeService resumeService;

    public ResumeController(ResumeService resumeService) {
        this.resumeService = resumeService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResumeDetailResponse> uploadResume(
        @AuthenticationPrincipal UserPrincipal principal,
        @RequestParam("file") MultipartFile file,
        @RequestParam(value = "title", required = false) String title,
        @RequestParam(value = "analyze", defaultValue = "true") boolean analyze
    ) {
        ResumeDetailResponse response = resumeService.uploadResume(principal.getId(), title, file, analyze);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PostMapping("/{id}/analyze")
    public ResponseEntity<ResumeDetailResponse> analyzeResume(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long id
    ) {
        return ResponseEntity.ok(resumeService.analyzeResume(principal.getId(), id));
    }

    @GetMapping
    public ResponseEntity<List<ResumeSummaryResponse>> listResumes(
        @AuthenticationPrincipal UserPrincipal principal
    ) {
        return ResponseEntity.ok(resumeService.listUserResumes(principal.getId()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ResumeDetailResponse> getResume(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long id
    ) {
        return ResponseEntity.ok(resumeService.getResumeDetail(principal.getId(), id));
    }

    @GetMapping("/{id}/file")
    public ResponseEntity<Resource> downloadResumeFile(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long id
    ) {
        ResumeDetailResponse detail = resumeService.getResumeDetail(principal.getId(), id);
        Resource resource = resumeService.loadResumePdf(principal.getId(), id);
        return ResponseEntity.ok()
            .contentType(MediaType.APPLICATION_PDF)
            .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + detail.originalFilename() + "\"")
            .body(resource);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteResume(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long id
    ) {
        resumeService.deleteResume(principal.getId(), id);
        return ResponseEntity.noContent().build();
    }
}
