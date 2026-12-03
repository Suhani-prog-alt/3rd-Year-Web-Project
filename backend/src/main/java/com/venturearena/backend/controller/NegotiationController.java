package com.venturearena.backend.controller;

import com.venturearena.backend.config.RequireRole;
import com.venturearena.backend.dto.*;
import com.venturearena.backend.enums.UserRole;
import com.venturearena.backend.service.NegotiationService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/pitches")
public class NegotiationController {

    private final NegotiationService negotiationService;

    public NegotiationController(NegotiationService negotiationService) {
        this.negotiationService = negotiationService;
    }

    @PostMapping("/{id}/start")
    @RequireRole({UserRole.HOST, UserRole.FOUNDER})
    public ResponseEntity<NegotiationSessionResponse> startNegotiation(@PathVariable Long id) {
        return ResponseEntity.ok(negotiationService.startNegotiation(id));
    }

    @GetMapping("/{id}/session")
    @RequireRole({UserRole.FOUNDER, UserRole.HOST, UserRole.INVESTOR, UserRole.AUDIENCE, UserRole.AI_ENGINE})
    public ResponseEntity<SessionDetailsResponse> getSessionDetails(@PathVariable Long id) {
        return ResponseEntity.ok(negotiationService.getSessionDetails(id));
    }

    @GetMapping("/{id}/turns")
    @RequireRole({UserRole.FOUNDER, UserRole.HOST, UserRole.INVESTOR, UserRole.AUDIENCE, UserRole.AI_ENGINE})
    public ResponseEntity<List<NegotiationTurnResponse>> getTurns(@PathVariable Long id) {
        return ResponseEntity.ok(negotiationService.getSessionDetails(id).turns());
    }

    @GetMapping("/{id}/investors")
    @RequireRole({UserRole.FOUNDER, UserRole.HOST, UserRole.INVESTOR, UserRole.AUDIENCE, UserRole.AI_ENGINE})
    public ResponseEntity<List<InvestorPersonaResponse>> getInvestors(@PathVariable Long id) {
        return ResponseEntity.ok(negotiationService.getInvestorsForPitch(id));
    }

    @PostMapping("/{id}/questions")
    @RequireRole({UserRole.INVESTOR, UserRole.AI_ENGINE, UserRole.HOST})
    public ResponseEntity<NegotiationTurnResponse> submitQuestion(
            @PathVariable Long id,
            @Valid @RequestBody QuestionRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(negotiationService.submitQuestion(id, request));
    }

    @PostMapping("/{id}/answers")
    @RequireRole({UserRole.FOUNDER, UserRole.HOST})
    public ResponseEntity<NegotiationTurnResponse> submitAnswer(
            @PathVariable Long id,
            @Valid @RequestBody AnswerRequest request) {
        return ResponseEntity.ok(negotiationService.submitFounderAnswer(id, request));
    }

    @PostMapping("/{id}/advance")
    @RequireRole({UserRole.HOST})
    public ResponseEntity<NegotiationSessionResponse> advanceSession(@PathVariable Long id) {
        return ResponseEntity.ok(negotiationService.advanceSession(id));
    }

    @PostMapping("/{id}/complete")
    @RequireRole({UserRole.HOST})
    public ResponseEntity<NegotiationSessionResponse> completeSession(@PathVariable Long id) {
        return ResponseEntity.ok(negotiationService.completeSession(id));
    }
}
