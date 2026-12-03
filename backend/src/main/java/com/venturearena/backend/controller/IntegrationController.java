package com.venturearena.backend.controller;

import com.venturearena.backend.config.RequireRole;
import com.venturearena.backend.dto.*;
import com.venturearena.backend.enums.UserRole;
import com.venturearena.backend.service.AiEngineClient;
import com.venturearena.backend.service.FinancialCalculationService;
import com.venturearena.backend.service.NegotiationService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class IntegrationController {

    private final NegotiationService negotiationService;
    private final FinancialCalculationService financialCalculationService;
    private final AiEngineClient aiEngineClient;
    private final com.venturearena.backend.service.RoutingAiEngineClient routingAiEngineClient;

    @Value("${app.security.demo-mode:false}")
    private boolean demoMode;

    public IntegrationController(
            NegotiationService negotiationService,
            FinancialCalculationService financialCalculationService,
            AiEngineClient aiEngineClient,
            com.venturearena.backend.service.RoutingAiEngineClient routingAiEngineClient) {
        this.negotiationService = negotiationService;
        this.financialCalculationService = financialCalculationService;
        this.aiEngineClient = aiEngineClient;
        this.routingAiEngineClient = routingAiEngineClient;
    }

    @GetMapping("/health")
    public ResponseEntity<HealthStatusResponse> health() {
        boolean aiConnected = aiEngineClient.isLiveAiConnected();
        return ResponseEntity.ok(new HealthStatusResponse(
                "UP",
                "pitch-arena-backend",
                demoMode,
                aiConnected,
                routingAiEngineClient.getActiveMode()
        ));
    }

    @GetMapping("/investors")
    @RequireRole({UserRole.FOUNDER, UserRole.HOST, UserRole.INVESTOR, UserRole.AUDIENCE, UserRole.AI_ENGINE})
    public ResponseEntity<List<InvestorPersonaResponse>> getAllInvestors() {
        return ResponseEntity.ok(negotiationService.getAllInvestors());
    }

    @PostMapping("/finance/calculate")
    @RequireRole({UserRole.FOUNDER, UserRole.HOST, UserRole.INVESTOR, UserRole.AI_ENGINE})
    public ResponseEntity<FinancialPreviewResponse> calculateFinancials(
            @Valid @RequestBody FinancialPreviewRequest request) {
        return ResponseEntity.ok(financialCalculationService.previewCalculations(request));
    }
}
