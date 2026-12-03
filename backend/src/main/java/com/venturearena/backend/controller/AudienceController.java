package com.venturearena.backend.controller;

import com.venturearena.backend.config.RequireRole;
import com.venturearena.backend.dto.AudienceFeedbackRequest;
import com.venturearena.backend.dto.AudienceFeedbackResponse;
import com.venturearena.backend.dto.AudienceVoteRequest;
import com.venturearena.backend.dto.AudienceVoteSummaryResponse;
import com.venturearena.backend.enums.UserRole;
import com.venturearena.backend.service.AudienceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pitches")
public class AudienceController {

    private final AudienceService audienceService;

    public AudienceController(AudienceService audienceService) {
        this.audienceService = audienceService;
    }

    @GetMapping("/{id}/audience")
    @RequireRole({UserRole.FOUNDER, UserRole.HOST, UserRole.INVESTOR, UserRole.AUDIENCE, UserRole.AI_ENGINE})
    public ResponseEntity<com.venturearena.backend.dto.AudienceOverviewResponse> getAudienceOverview(
            @PathVariable Long id) {
        return ResponseEntity.ok(audienceService.getAudienceOverview(id));
    }

    @PostMapping("/{id}/audience-votes")
    @RequireRole({UserRole.AUDIENCE, UserRole.HOST})
    public ResponseEntity<AudienceVoteSummaryResponse> submitVote(
            @PathVariable Long id,
            @Valid @RequestBody AudienceVoteRequest request) {
        return ResponseEntity.ok(audienceService.submitVote(id, request));
    }

    @PostMapping("/{id}/feedback")
    @RequireRole({UserRole.AUDIENCE, UserRole.HOST})
    public ResponseEntity<AudienceFeedbackResponse> submitFeedback(
            @PathVariable Long id,
            @Valid @RequestBody AudienceFeedbackRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(audienceService.submitFeedback(id, request));
    }
}
