package com.venturearena.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.venturearena.backend.entity.InvestorPersona;
import com.venturearena.backend.exception.ApiException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

/**
 * Integrated Azure OpenAI service with bounded retries, interrupt restoration,
 * and consistent error translation for Member 3 (Ai-Engineering).
 */
@Service
public class AzurePitchAiService {

    private static final int MAX_ATTEMPTS = 3;

    private final String endpoint;
    private final String key;
    private final String deployment;
    private final ObjectMapper mapper;
    private final HttpClient client;

    public AzurePitchAiService(
            ObjectMapper mapper,
            @Value("${AZURE_AI_ENDPOINT:}") String endpoint,
            @Value("${AZURE_AI_KEY:}") String key,
            @Value("${AZURE_AI_DEPLOYMENT:gpt-4.1-mini}") String deployment) {
        this.mapper = mapper;
        this.endpoint = endpoint != null ? endpoint.trim() : "";
        this.key = key != null ? key.trim() : "";
        this.deployment = deployment != null ? deployment.trim() : "gpt-4.1-mini";
        this.client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    }

    public boolean isConfigured() {
        return !endpoint.isBlank() && !key.isBlank();
    }

    public JsonNode analyze(String pitch) {
        return complete(
                "Extract startupName, problemStatement, proposedSolution, customers, revenue, costs, "
                        + "fundingRequirement and equityPercentage from this pitch. "
                        + "Use null for missing facts. Do not invent financial values. Return only JSON.",
                pitch
        );
    }

    public JsonNode assess(InvestorPersona persona, String pitch, String conversation) {
        String instruction = "You are " + persona.getName() + ", an investor in an educational pitch simulation. "
                + "Specialization: " + persona.getSpecialization() + ". "
                + "Style: " + persona.getPersonality() + ". "
                + "Evaluation criteria: " + persona.getEvaluationCriteria() + ". "
                + "Assess only supplied facts. Return JSON with fields: "
                + "businessScore (0-10), marketScore (0-10), financialScore (0-10), "
                + "technologyScore (0-10), riskScore (0-10), overallScore (0-10), "
                + "strengths, weaknesses, privateFeedback. Do not invent financial figures.";
        return complete(instruction, "Pitch:\n" + pitch + "\nConversation:\n" + conversation);
    }

    public String ask(InvestorPersona persona, String pitch, String conversation) {
        JsonNode answer = complete(
                "You are " + persona.getName() + ", an investor in an educational pitch simulation. "
                        + "Specialization: " + persona.getSpecialization() + ". "
                        + "Style: " + persona.getPersonality() + ". "
                        + "Ask one concise question based only on supplied facts. Return JSON with a message field.",
                "Pitch:\n" + pitch + "\nConversation:\n" + conversation
        );
        return answer.path("message").asText();
    }

    private JsonNode complete(String instruction, String input) {
        if (!isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Azure AI is not configured");
        }
        String body;
        try {
            body = mapper.writeValueAsString(Map.of(
                    "model", deployment,
                    "messages", List.of(
                            Map.of("role", "system", "content", instruction),
                            Map.of("role", "user", "content", input)
                    ),
                    "response_format", Map.of("type", "json_object"),
                    "max_tokens", 500
            ));
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to serialize AI request payload");
        }

        String url = endpoint.replaceAll("/+$", "") + "/chat/completions";
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .header("api-key", key)
                .header("Content-Type", "application/json")
                .timeout(Duration.ofSeconds(30))
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        Exception lastError = null;
        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            try {
                HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
                int status = response.statusCode();
                if (status / 100 == 2) {
                    return parseContentJson(response.body());
                }
                if ((status == 429 || status >= 500) && attempt < MAX_ATTEMPTS) {
                    backoff(attempt);
                    continue;
                }
                throw new ApiException(HttpStatus.BAD_GATEWAY, "Azure AI returned HTTP " + status);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Azure AI request was interrupted");
            } catch (IOException ex) {
                lastError = ex;
                if (attempt < MAX_ATTEMPTS) {
                    backoff(attempt);
                    continue;
                }
            }
        }
        throw new ApiException(
                HttpStatus.BAD_GATEWAY,
                "Azure AI communication failed after retries"
                        + (lastError != null ? ": " + lastError.getMessage() : "")
        );
    }

    private JsonNode parseContentJson(String rawBody) throws IOException {
        JsonNode result = mapper.readTree(rawBody);
        JsonNode content = result.path("choices").path(0).path("message").path("content");
        if (!content.isTextual() || content.asText().isBlank()) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Azure AI response was missing JSON content");
        }
        try {
            return mapper.readTree(content.asText());
        } catch (IOException ex) {
            throw new ApiException(HttpStatus.BAD_GATEWAY, "Azure AI returned malformed JSON content");
        }
    }

    private void backoff(int attempt) {
        try {
            Thread.sleep(250L * attempt);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "Azure AI retry wait interrupted");
        }
    }
}
