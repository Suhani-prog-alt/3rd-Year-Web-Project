package com.venturearena.backend.controller;

import com.venturearena.backend.config.RequireRole;
import com.venturearena.backend.dto.InvestorPersonaResponse;
import com.venturearena.backend.entity.InvestorPersona;
import com.venturearena.backend.entity.Pitch;
import com.venturearena.backend.entity.Startup;
import com.venturearena.backend.enums.ArenaEventType;
import com.venturearena.backend.enums.UserRole;
import com.venturearena.backend.exception.BusinessValidationException;
import com.venturearena.backend.repository.InvestorPersonaRepository;
import com.venturearena.backend.service.AiEngineClient;
import com.venturearena.backend.service.ArenaWebSocketService;
import com.venturearena.backend.service.NegotiationService;
import com.venturearena.backend.service.PitchExtractionService;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Compatibility endpoints matching Member 3's /api/member3/* routes,
 * integrated with the shared JPA database, PDFBox extractor, Azure AI router, and WebSocket hub.
 */
@RestController
@RequestMapping("/api/member3")
public class Member3CompatController {

    private final PitchExtractionService pitchExtractionService;
    private final NegotiationService negotiationService;
    private final AiEngineClient aiEngineClient;
    private final InvestorPersonaRepository investorPersonaRepository;
    private final SimpMessagingTemplate messagingTemplate;
    private final ArenaWebSocketService arenaWebSocketService;

    public Member3CompatController(
            PitchExtractionService pitchExtractionService,
            NegotiationService negotiationService,
            AiEngineClient aiEngineClient,
            InvestorPersonaRepository investorPersonaRepository,
            SimpMessagingTemplate messagingTemplate,
            ArenaWebSocketService arenaWebSocketService) {
        this.pitchExtractionService = pitchExtractionService;
        this.negotiationService = negotiationService;
        this.aiEngineClient = aiEngineClient;
        this.investorPersonaRepository = investorPersonaRepository;
        this.messagingTemplate = messagingTemplate;
        this.arenaWebSocketService = arenaWebSocketService;
    }

    @PostMapping(value = "/pdf/extract", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @RequireRole({UserRole.FOUNDER, UserRole.HOST, UserRole.AI_ENGINE})
    public ResponseEntity<Map<String, Object>> extract(@RequestParam("file") MultipartFile file) {
        return ResponseEntity.ok(pitchExtractionService.extractRawPdfPreview(file));
    }

    @GetMapping("/personas")
    @RequireRole({UserRole.FOUNDER, UserRole.HOST, UserRole.INVESTOR, UserRole.AUDIENCE, UserRole.AI_ENGINE})
    public ResponseEntity<List<InvestorPersonaResponse>> personas() {
        return ResponseEntity.ok(negotiationService.getAllInvestors());
    }

    @PostMapping("/pitches/analyze")
    @RequireRole({UserRole.FOUNDER, UserRole.HOST, UserRole.AI_ENGINE})
    public ResponseEntity<Map<String, String>> analyze(@RequestBody Member3PitchRequest request) {
        if (request == null || request.pitch() == null || request.pitch().isBlank()) {
            throw new BusinessValidationException("Pitch text is required");
        }
        return ResponseEntity.ok(aiEngineClient.extractStructuredFields(request.pitch()));
    }

    @PostMapping("/pitches/{pitchId}/investors/{personaId}/question")
    @RequireRole({UserRole.INVESTOR, UserRole.AI_ENGINE, UserRole.HOST})
    public ResponseEntity<Map<String, String>> generateQuestion(
            @PathVariable Long pitchId,
            @PathVariable String personaId,
            @RequestBody Member3PitchRequest request) {
        if (request == null || request.pitch() == null || request.pitch().isBlank()) {
            throw new BusinessValidationException("Pitch text is required");
        }
        InvestorPersona persona = resolvePersona(personaId);

        Startup tempStartup = new Startup();
        tempStartup.setStartupName("Pitch #" + pitchId);
        Pitch tempPitch = new Pitch();
        tempPitch.setId(pitchId);
        tempPitch.setStartup(tempStartup);
        tempPitch.setExtractedText(request.pitch());

        String message = aiEngineClient.generateInvestorQuestion(tempPitch, persona, List.of());

        Map<String, String> event = new LinkedHashMap<>();
        event.put("pitchId", Long.toString(pitchId));
        event.put("personaId", Long.toString(persona.getId()));
        event.put("personaName", persona.getName());
        event.put("message", message);

        messagingTemplate.convertAndSend("/topic/pitches/" + pitchId + "/questions", event);
        arenaWebSocketService.publishPitchEvent(
                pitchId,
                ArenaEventType.INVESTOR_QUESTION_PUBLISHED,
                persona.getName() + " generated a question",
                event
        );
        return ResponseEntity.ok(event);
    }

    private InvestorPersona resolvePersona(String personaId) {
        try {
            long numericId = Long.parseLong(personaId);
            return investorPersonaRepository.findById(numericId)
                    .orElseThrow(() -> new BusinessValidationException("Unknown investor persona: " + personaId));
        } catch (NumberFormatException ignored) {
            List<InvestorPersona> all = investorPersonaRepository.findAll(Sort.by(Sort.Direction.ASC, "id"));
            return all.stream()
                    .filter(p -> p.getName().toLowerCase().contains(personaId.toLowerCase()))
                    .findFirst()
                    .orElseThrow(() -> new BusinessValidationException("Unknown investor persona: " + personaId));
        }
    }

    public record Member3PitchRequest(String pitch, String conversation) {
    }
}
