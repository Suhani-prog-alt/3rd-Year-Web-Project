package com.venturearena.backend.controller;

import com.venturearena.backend.config.RequireRole;
import com.venturearena.backend.dto.InvestorAssessmentRequest;
import com.venturearena.backend.dto.InvestorAssessmentResponse;
import com.venturearena.backend.dto.PitchHistoryResponse;
import com.venturearena.backend.dto.ScorecardResponse;
import com.venturearena.backend.enums.UserRole;
import com.venturearena.backend.service.ScorecardService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/pitches")
public class ScorecardController {

    private final ScorecardService scorecardService;

    public ScorecardController(ScorecardService scorecardService) {
        this.scorecardService = scorecardService;
    }

    @GetMapping("/{id}/scorecard")
    @RequireRole({UserRole.FOUNDER, UserRole.HOST, UserRole.INVESTOR, UserRole.AUDIENCE, UserRole.AI_ENGINE})
    public ResponseEntity<ScorecardResponse> getScorecard(@PathVariable Long id) {
        return ResponseEntity.ok(scorecardService.generateOrRetrieveScorecard(id));
    }

    @GetMapping("/{id}/history")
    @RequireRole({UserRole.FOUNDER, UserRole.HOST, UserRole.INVESTOR, UserRole.AUDIENCE, UserRole.AI_ENGINE})
    public ResponseEntity<PitchHistoryResponse> getHistory(@PathVariable Long id) {
        return ResponseEntity.ok(scorecardService.getPitchHistory(id));
    }

    @PostMapping("/{id}/assessments")
    @RequireRole({UserRole.AI_ENGINE, UserRole.INVESTOR, UserRole.HOST})
    public ResponseEntity<InvestorAssessmentResponse> submitAssessment(
            @PathVariable Long id,
            @Valid @RequestBody InvestorAssessmentRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(scorecardService.saveAssessment(id, request));
    }
}
