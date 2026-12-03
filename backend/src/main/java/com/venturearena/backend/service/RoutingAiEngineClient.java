package com.venturearena.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.venturearena.backend.dto.InvestorAssessmentRequest;
import com.venturearena.backend.entity.InvestorPersona;
import com.venturearena.backend.entity.NegotiationTurn;
import com.venturearena.backend.entity.Pitch;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Primary AiEngineClient router:
 * 1. Uses AzurePitchAiService when AZURE_AI_ENDPOINT and AZURE_AI_KEY are configured.
 * 2. Otherwise uses Member 3's external HTTP AI service when app.ai.engine-url is configured.
 * 3. Otherwise falls back safely to MockAiEngineClient without fabricating scores or metrics.
 */
@Service
@Primary
public class RoutingAiEngineClient implements AiEngineClient {

    private static final Logger log = LoggerFactory.getLogger(RoutingAiEngineClient.class);

    private final AzurePitchAiService azurePitchAiService;
    private final MockAiEngineClient mockAiEngineClient;
    private final String aiEngineUrl;
    private final RestClient restClient;

    public RoutingAiEngineClient(
            AzurePitchAiService azurePitchAiService,
            MockAiEngineClient mockAiEngineClient,
            @Value("${app.ai.engine-url:}") String aiEngineUrl) {
        this.azurePitchAiService = azurePitchAiService;
        this.mockAiEngineClient = mockAiEngineClient;
        this.aiEngineUrl = aiEngineUrl != null ? aiEngineUrl.trim().replaceAll("/+$", "") : "";
        this.restClient = RestClient.builder().build();
    }

    @Override
    public Map<String, String> extractStructuredFields(String rawPdfText) {
        if (rawPdfText == null || rawPdfText.isBlank()) {
            return Map.of();
        }
        if (azurePitchAiService.isConfigured()) {
            try {
                JsonNode node = azurePitchAiService.analyze(rawPdfText);
                Map<String, String> extracted = new LinkedHashMap<>();
                node.fields().forEachRemaining(entry -> {
                    if (!entry.getValue().isNull() && !entry.getValue().asText().isBlank()) {
                        extracted.put(entry.getKey(), entry.getValue().asText());
                    }
                });
                return extracted;
            } catch (Exception ex) {
                log.warn("Azure AI analyze failed ({}); falling back to local parser", ex.getMessage());
            }
        }
        if (!aiEngineUrl.isBlank()) {
            try {
                Map<String, String> response = restClient.post()
                        .uri(aiEngineUrl + "/extract")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(Map.of("rawText", rawPdfText))
                        .retrieve()
                        .body(new ParameterizedTypeReference<>() {});
                return response != null ? response : Map.of();
            } catch (Exception ex) {
                log.warn("External AI /extract unavailable ({}); falling back to local parser", ex.getMessage());
            }
        }
        return mockAiEngineClient.extractStructuredFields(rawPdfText);
    }

    @Override
    public String generateInvestorQuestion(Pitch pitch, InvestorPersona investor, List<NegotiationTurn> history) {
        if (azurePitchAiService.isConfigured()) {
            try {
                String pitchText = formatPitchSummary(pitch);
                String conversation = formatConversation(history);
                String msg = azurePitchAiService.ask(investor, pitchText, conversation);
                if (msg != null && !msg.isBlank()) {
                    return msg;
                }
            } catch (Exception ex) {
                log.warn("Azure AI ask failed ({}); falling back", ex.getMessage());
            }
        }
        if (!aiEngineUrl.isBlank()) {
            try {
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("pitchId", pitch.getId());
                body.put("startupName", pitch.getStartup() != null ? pitch.getStartup().getStartupName() : null);
                body.put("problemStatement", pitch.getProblemStatement());
                body.put("proposedSolution", pitch.getProposedSolution());
                body.put("fundingRequirement", pitch.getFundingRequirement());
                body.put("preMoneyValuation", pitch.getPreMoneyValuation());
                body.put("investorId", investor.getId());
                body.put("investorName", investor.getName());
                body.put("specialization", investor.getSpecialization());
                body.put("personality", investor.getPersonality());
                body.put("turnCount", history != null ? history.size() : 0);

                Map<String, Object> response = restClient.post()
                        .uri(aiEngineUrl + "/generate-question")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(new ParameterizedTypeReference<>() {});
                if (response != null && response.get("question") != null) {
                    return response.get("question").toString();
                }
            } catch (Exception ex) {
                log.warn("External AI /generate-question unavailable ({}); falling back", ex.getMessage());
            }
        }
        return mockAiEngineClient.generateInvestorQuestion(pitch, investor, history);
    }

    @Override
    public Optional<InvestorAssessmentRequest> generateAssessment(
            Pitch pitch, InvestorPersona investor, List<NegotiationTurn> history) {
        if (azurePitchAiService.isConfigured()) {
            try {
                JsonNode node = azurePitchAiService.assess(
                        investor, formatPitchSummary(pitch), formatConversation(history));
                return Optional.of(toAssessmentRequest(investor.getId(), node));
            } catch (Exception ex) {
                log.warn("Azure AI assess failed ({}); assessment remains pending", ex.getMessage());
                return Optional.empty();
            }
        }
        if (!aiEngineUrl.isBlank()) {
            try {
                Map<String, Object> body = new LinkedHashMap<>();
                body.put("pitchId", pitch.getId());
                body.put("investorId", investor.getId());
                body.put("investorName", investor.getName());
                body.put("turnCount", history != null ? history.size() : 0);

                InvestorAssessmentRequest response = restClient.post()
                        .uri(aiEngineUrl + "/assess")
                        .contentType(MediaType.APPLICATION_JSON)
                        .body(body)
                        .retrieve()
                        .body(InvestorAssessmentRequest.class);
                return Optional.ofNullable(response);
            } catch (Exception ex) {
                log.warn("External AI /assess unavailable ({}); assessment remains pending", ex.getMessage());
            }
        }
        return Optional.empty();
    }

    @Override
    public boolean isLiveAiConnected() {
        return azurePitchAiService.isConfigured() || !aiEngineUrl.isBlank();
    }

    public String getActiveMode() {
        if (azurePitchAiService.isConfigured()) {
            return "AZURE_OPENAI";
        }
        if (!aiEngineUrl.isBlank()) {
            return "EXTERNAL_HTTP_AI";
        }
        return "MOCK_FALLBACK";
    }

    private InvestorAssessmentRequest toAssessmentRequest(Long investorId, JsonNode node) {
        JsonNode root = node.has("assessment") && node.get("assessment").isObject()
                ? node.get("assessment")
                : node;
        return new InvestorAssessmentRequest(
                investorId,
                decimalOrNull(root, "businessScore"),
                decimalOrNull(root, "marketScore"),
                decimalOrNull(root, "financialScore"),
                decimalOrNull(root, "technologyScore"),
                decimalOrNull(root, "riskScore"),
                decimalOrNull(root, "overallScore"),
                textOrNull(root, "strengths"),
                textOrNull(root, "weaknesses"),
                textOrNull(root, "privateFeedback") != null
                        ? textOrNull(root, "privateFeedback")
                        : textOrNull(node, "message")
        );
    }

    private BigDecimal decimalOrNull(JsonNode node, String field) {
        JsonNode value = node.path(field);
        if (value.isNumber()) {
            return value.decimalValue();
        }
        if (value.isTextual()) {
            try {
                return new BigDecimal(value.asText().trim());
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return null;
    }

    private String textOrNull(JsonNode node, String field) {
        JsonNode value = node.path(field);
        return value.isTextual() && !value.asText().isBlank() ? value.asText() : null;
    }

    private String formatPitchSummary(Pitch pitch) {
        return String.format(
                "Startup: %s | Problem: %s | Solution: %s | Revenue: %s | Ask: %s | PreMoney: %s | Extracted: %s",
                pitch.getStartup() != null ? pitch.getStartup().getStartupName() : "",
                nullSafe(pitch.getProblemStatement()),
                nullSafe(pitch.getProposedSolution()),
                pitch.getRevenue() != null ? pitch.getRevenue().toPlainString() : "N/A",
                pitch.getFundingRequirement() != null ? pitch.getFundingRequirement().toPlainString() : "N/A",
                pitch.getPreMoneyValuation() != null ? pitch.getPreMoneyValuation().toPlainString() : "N/A",
                nullSafe(pitch.getExtractedText())
        );
    }

    private String formatConversation(List<NegotiationTurn> history) {
        if (history == null || history.isEmpty()) {
            return "";
        }
        return history.stream()
                .map(t -> t.getInvestor().getName() + ": " + t.getQuestion()
                        + (t.getFounderResponse() != null ? "\nFounder: " + t.getFounderResponse() : ""))
                .collect(Collectors.joining("\n"));
    }

    private String nullSafe(String s) {
        return s != null ? s : "";
    }
}
