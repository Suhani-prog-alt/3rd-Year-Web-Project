package com.venturearena.backend.controller;

import com.venturearena.backend.config.RequireRole;
import com.venturearena.backend.dto.*;
import com.venturearena.backend.enums.UserRole;
import com.venturearena.backend.service.PitchService;
import com.venturearena.backend.service.ScorecardService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ai/pitches")
public class AiIntegrationController {

    private final PitchService pitchService;
    private final ScorecardService scorecardService;

    public AiIntegrationController(PitchService pitchService, ScorecardService scorecardService) {
        this.pitchService = pitchService;
        this.scorecardService = scorecardService;
    }

    @GetMapping("/{id}/context")
    @RequireRole({UserRole.AI_ENGINE, UserRole.HOST})
    public ResponseEntity<AiPitchContextResponse> getPitchContextForAi(@PathVariable Long id) {
        return ResponseEntity.ok(scorecardService.getAiPitchContext(id));
    }

    @PostMapping("/{id}/extracted-fields")
    @RequireRole({UserRole.AI_ENGINE, UserRole.HOST})
    public ResponseEntity<PitchResponse> applyExtractedFields(
            @PathVariable Long id,
            @Valid @RequestBody AiExtractedFieldsRequest request) {
        return ResponseEntity.ok(pitchService.applyAiExtractedFields(id, request));
    }

    @PostMapping("/{id}/assessments/batch")
    @RequireRole({UserRole.AI_ENGINE, UserRole.INVESTOR, UserRole.HOST})
    public ResponseEntity<List<InvestorAssessmentResponse>> submitBatchAssessments(
            @PathVariable Long id,
            @NotEmpty(message = "At least one assessment is required")
            @RequestBody List<@Valid InvestorAssessmentRequest> requests) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(scorecardService.saveBatchAssessments(id, requests));
    }

    @GetMapping("/{id}/assessments")
    @RequireRole({UserRole.AI_ENGINE, UserRole.INVESTOR, UserRole.HOST})
    public ResponseEntity<List<AiAssessmentInternalResponse>> getInternalAssessments(@PathVariable Long id) {
        return ResponseEntity.ok(scorecardService.getInternalAssessments(id));
    }

    @PostMapping("/{id}/assess")
    @RequireRole({UserRole.AI_ENGINE, UserRole.HOST})
    public ResponseEntity<List<InvestorAssessmentResponse>> triggerAiAssessment(
            @PathVariable Long id,
            @RequestParam(value = "investorId", required = false) Long investorId) {
        return ResponseEntity.ok(scorecardService.generateAndPersistAiAssessments(id, investorId));
    }
}
