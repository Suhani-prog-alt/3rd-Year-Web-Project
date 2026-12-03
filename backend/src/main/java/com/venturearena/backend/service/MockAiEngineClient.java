package com.venturearena.backend.service;

import com.venturearena.backend.dto.InvestorAssessmentRequest;
import com.venturearena.backend.entity.InvestorPersona;
import com.venturearena.backend.entity.NegotiationTurn;
import com.venturearena.backend.entity.Pitch;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Default fallback AI integration used until Member 3's LLM service is connected.
 * Never fabricates missing financial values or evaluation scores.
 */
@Service
public class MockAiEngineClient implements AiEngineClient {

    @Override
    public Map<String, String> extractStructuredFields(String rawPdfText) {
        Map<String, String> fields = new LinkedHashMap<>();
        if (rawPdfText == null || rawPdfText.isBlank()) {
            return fields;
        }
        String[] lines = rawPdfText.split("\\r?\\n");
        for (String line : lines) {
            String trimmed = line.trim();
            String lower = trimmed.toLowerCase(Locale.ROOT);
            if (lower.startsWith("problem:") && trimmed.length() > 8) {
                fields.putIfAbsent("problemStatement", trimmed.substring(8).trim());
            } else if (lower.startsWith("solution:") && trimmed.length() > 9) {
                fields.putIfAbsent("proposedSolution", trimmed.substring(9).trim());
            } else if (lower.startsWith("traction:") && trimmed.length() > 9) {
                fields.putIfAbsent("traction", trimmed.substring(9).trim());
            } else if (lower.startsWith("team:") && trimmed.length() > 5) {
                fields.putIfAbsent("teamDetails", trimmed.substring(5).trim());
            }
        }
        return fields;
    }

    @Override
    public String generateInvestorQuestion(Pitch pitch, InvestorPersona investor, List<NegotiationTurn> history) {
        String startupName = pitch.getStartup() != null ? pitch.getStartup().getStartupName() : "your startup";
        return String.format(
                "[%s - %s] Regarding %s: can you walk us through your unit economics and defensibility behind your %s funding ask?",
                investor.getName(),
                investor.getSpecialization(),
                startupName,
                pitch.getFundingRequirement() != null ? pitch.getFundingRequirement().toPlainString() : "proposed"
        );
    }

    @Override
    public Optional<InvestorAssessmentRequest> generateAssessment(
            Pitch pitch, InvestorPersona investor, List<NegotiationTurn> history) {
        // Do not fabricate investor scores or evaluations when live AI is not connected.
        return Optional.empty();
    }

    @Override
    public boolean isLiveAiConnected() {
        return false;
    }
}
