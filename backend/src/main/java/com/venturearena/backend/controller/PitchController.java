package com.venturearena.backend.controller;

import com.venturearena.backend.config.RequireRole;
import com.venturearena.backend.dto.CreatePitchRequest;
import com.venturearena.backend.dto.PitchExtractionResponse;
import com.venturearena.backend.dto.PitchResponse;
import com.venturearena.backend.dto.UpdatePitchRequest;
import com.venturearena.backend.enums.UserRole;
import com.venturearena.backend.service.PitchExtractionService;
import com.venturearena.backend.service.PitchService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/pitches")
public class PitchController {

    private final PitchService pitchService;
    private final PitchExtractionService pitchExtractionService;

    public PitchController(PitchService pitchService, PitchExtractionService pitchExtractionService) {
        this.pitchService = pitchService;
        this.pitchExtractionService = pitchExtractionService;
    }

    @PostMapping
    @RequireRole({UserRole.FOUNDER, UserRole.HOST})
    public ResponseEntity<PitchResponse> createPitch(@Valid @RequestBody CreatePitchRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(pitchService.createPitch(request));
    }

    @GetMapping
    @RequireRole({UserRole.FOUNDER, UserRole.HOST, UserRole.INVESTOR, UserRole.AUDIENCE, UserRole.AI_ENGINE})
    public ResponseEntity<java.util.List<PitchResponse>> listPitches() {
        return ResponseEntity.ok(pitchService.listPitches());
    }

    @GetMapping("/{id}")
    @RequireRole({UserRole.FOUNDER, UserRole.HOST, UserRole.INVESTOR, UserRole.AUDIENCE, UserRole.AI_ENGINE})
    public ResponseEntity<PitchResponse> getPitch(@PathVariable Long id) {
        return ResponseEntity.ok(pitchService.getPitch(id));
    }

    @PutMapping("/{id}")
    @RequireRole({UserRole.FOUNDER, UserRole.HOST})
    public ResponseEntity<PitchResponse> updatePitch(
            @PathVariable Long id,
            @Valid @RequestBody UpdatePitchRequest request) {
        return ResponseEntity.ok(pitchService.updatePitch(id, request));
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequireRole({UserRole.FOUNDER, UserRole.HOST})
    public ResponseEntity<PitchExtractionResponse> uploadPitchPdfWithoutId(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "pitchId", required = false) Long pitchId) {
        return ResponseEntity.ok(pitchExtractionService.extractAndStorePdf(pitchId, file));
    }

    @PostMapping(value = "/{id}/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequireRole({UserRole.FOUNDER, UserRole.HOST})
    public ResponseEntity<PitchExtractionResponse> uploadPitchPdf(
            @PathVariable Long id,
            @RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(pitchExtractionService.extractAndStorePdf(id, file));
    }
}
