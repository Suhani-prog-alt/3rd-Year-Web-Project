package com.venturearena.backend.controller;

import com.venturearena.backend.config.RequireRole;
import com.venturearena.backend.dto.CounterOfferRequest;
import com.venturearena.backend.dto.CreateOfferRequest;
import com.venturearena.backend.dto.OfferResponse;
import com.venturearena.backend.enums.UserRole;
import com.venturearena.backend.service.OfferService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class OfferController {

    private final OfferService offerService;

    public OfferController(OfferService offerService) {
        this.offerService = offerService;
    }

    @GetMapping("/pitches/{id}/offers")
    @RequireRole({UserRole.FOUNDER, UserRole.HOST, UserRole.INVESTOR, UserRole.AUDIENCE, UserRole.AI_ENGINE})
    public ResponseEntity<java.util.List<OfferResponse>> getOffersForPitch(@PathVariable Long id) {
        return ResponseEntity.ok(offerService.getOffersForPitch(id));
    }

    @PostMapping("/pitches/{id}/offers")
    @RequireRole({UserRole.INVESTOR, UserRole.AI_ENGINE, UserRole.HOST})
    public ResponseEntity<OfferResponse> createOffer(
            @PathVariable Long id,
            @Valid @RequestBody CreateOfferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(offerService.createOffer(id, request));
    }

    @PostMapping("/offers/{id}/counter")
    @RequireRole({UserRole.FOUNDER, UserRole.INVESTOR, UserRole.AI_ENGINE, UserRole.HOST})
    public ResponseEntity<OfferResponse> counterOffer(
            @PathVariable Long id,
            @Valid @RequestBody CounterOfferRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(offerService.submitCounterOffer(id, request));
    }

    @PostMapping("/offers/{id}/accept")
    @RequireRole({UserRole.FOUNDER, UserRole.HOST})
    public ResponseEntity<OfferResponse> acceptOffer(@PathVariable Long id) {
        return ResponseEntity.ok(offerService.acceptOffer(id));
    }

    @PostMapping("/offers/{id}/reject")
    @RequireRole({UserRole.FOUNDER, UserRole.HOST})
    public ResponseEntity<OfferResponse> rejectOffer(@PathVariable Long id) {
        return ResponseEntity.ok(offerService.rejectOffer(id));
    }
}
