package com.exam.fullstackexam.member3;

import com.fasterxml.jackson.databind.JsonNode;
import java.io.IOException;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/member3")
public class Member3Controller {
    private final PitchPdfExtractor extractor;
    private final InvestorPersonas personas;
    private final AzurePitchAiService ai;
    private final SimpMessagingTemplate events;

    public Member3Controller(PitchPdfExtractor extractor, InvestorPersonas personas,
            AzurePitchAiService ai, SimpMessagingTemplate events) {
        this.extractor = extractor;
        this.personas = personas;
        this.ai = ai;
        this.events = events;
    }

    @PostMapping("/pdf/extract")
    public Map<String, Object> extract(@RequestParam("file") MultipartFile file) throws IOException {
        return extractor.extract(file);
    }

    @GetMapping("/personas")
    public List<InvestorPersona> personas() {
        return personas.all();
    }

    @PostMapping("/pitches/analyze")
    public JsonNode analyze(@RequestBody AiQuestionRequest request) throws IOException, InterruptedException {
        requirePitch(request);
        return ai.analyze(request.pitch());
    }

    @PostMapping("/pitches/{pitchId}/investors/{personaId}/assessment")
    public JsonNode assessment(@PathVariable long pitchId, @PathVariable String personaId,
            @RequestBody AiQuestionRequest request) throws IOException, InterruptedException {
        requirePitch(request);
        return ai.assess(personas.get(personaId), request.pitch(),
            request.conversation() == null ? "" : request.conversation());
    }

    @PostMapping("/pitches/{pitchId}/investors/{personaId}/question")
    public Map<String, String> question(@PathVariable long pitchId, @PathVariable String personaId,
            @RequestBody AiQuestionRequest request) throws IOException, InterruptedException {
        requirePitch(request);
        InvestorPersona persona = personas.get(personaId);
        String message = ai.ask(persona, request.pitch(), request.conversation() == null ? "" : request.conversation());
        Map<String, String> event = Map.of("pitchId", Long.toString(pitchId),
            "personaId", personaId, "personaName", persona.name(), "message", message);
        events.convertAndSend("/topic/pitches/" + pitchId + "/questions", event);
        return event;
    }

    public record AiQuestionRequest(String pitch, String conversation) {
    }

    private void requirePitch(AiQuestionRequest request) {
        if (request == null || request.pitch() == null || request.pitch().isBlank()) {
            throw new IllegalArgumentException("Pitch text is required");
        }
    }

    @org.springframework.web.bind.annotation.ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> badRequest(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Map.of("error", exception.getMessage()));
    }
}

