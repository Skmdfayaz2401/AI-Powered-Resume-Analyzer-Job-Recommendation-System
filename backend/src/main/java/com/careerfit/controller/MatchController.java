package com.careerfit.controller;

import com.careerfit.dto.match.JobMatchResponse;
import com.careerfit.security.UserPrincipal;
import com.careerfit.service.MatchingService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/matches")
public class MatchController {

    private final MatchingService matchingService;

    public MatchController(MatchingService matchingService) {
        this.matchingService = matchingService;
    }

    @PostMapping("/resume/{resumeId}/compute")
    public ResponseEntity<List<JobMatchResponse>> computeRecommendations(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long resumeId
    ) {
        return ResponseEntity.ok(matchingService.computeRecommendations(principal.getId(), resumeId));
    }

    @PostMapping("/resume/{resumeId}/job/{jobId}")
    public ResponseEntity<JobMatchResponse> matchSingleJob(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long resumeId,
        @PathVariable Long jobId
    ) {
        return ResponseEntity.ok(matchingService.matchSingleJob(principal.getId(), resumeId, jobId));
    }

    @GetMapping("/resume/{resumeId}")
    public ResponseEntity<List<JobMatchResponse>> getRecommendations(
        @AuthenticationPrincipal UserPrincipal principal,
        @PathVariable Long resumeId
    ) {
        return ResponseEntity.ok(matchingService.getRecommendations(principal.getId(), resumeId));
    }
}
