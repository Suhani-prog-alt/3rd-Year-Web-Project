package com.exam.fullstackexam.member3;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AzurePitchAiService {
    private final String endpoint;
    private final String key;
    private final String deployment;
    private final ObjectMapper mapper = new ObjectMapper();
    private final HttpClient client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();

    public AzurePitchAiService(
            @Value("${AZURE_AI_ENDPOINT:}") String endpoint,
            @Value("${AZURE_AI_KEY:}") String key,
            @Value("${AZURE_AI_DEPLOYMENT:gpt-4.1-mini}") String deployment) {
        this.endpoint = endpoint;
        this.key = key;
        this.deployment = deployment;
    }

    public JsonNode analyze(String pitch) throws IOException, InterruptedException {
        return complete("Extract startup name, problem, solution, customers, revenue, costs, ask and equity from this pitch. "
            + "Use null for missing facts. Return only JSON with those eight fields.", pitch);
    }

    public JsonNode assess(InvestorPersona persona, String pitch, String conversation)
            throws IOException, InterruptedException {
        String instruction = "You are " + persona.name() + ", an original investor in an educational pitch simulation. "
            + "Focus on " + persona.focus() + ". Be " + persona.style() + ". "
            + "Assess only supplied facts. Return JSON with message and assessment fields. "
            + "Keep feedback constructive and do not invent financial figures.";
        return complete(instruction, "Pitch:\n" + pitch + "\nConversation:\n" + conversation);
    }

    public String ask(InvestorPersona persona, String pitch, String conversation) throws IOException, InterruptedException {
        JsonNode answer = complete("You are " + persona.name() + ", an original investor in an educational pitch simulation. "
            + "Focus on " + persona.focus() + ". Be " + persona.style() + ". "
            + "Ask one concise question based only on supplied facts. Return JSON with a message field.",
            "Pitch:\n" + pitch + "\nConversation:\n" + conversation);
        return answer.path("message").asText();
    }

    private JsonNode complete(String instruction, String input) throws IOException, InterruptedException {
        if (endpoint.isBlank() || key.isBlank()) {
            throw new IllegalStateException("Set AZURE_AI_ENDPOINT and AZURE_AI_KEY");
        }
        String body = mapper.writeValueAsString(Map.of(
            "model", deployment,
            "messages", List.of(
                Map.of("role", "system", "content", instruction),
                Map.of("role", "user", "content", input)
            ),
            "response_format", Map.of("type", "json_object"),
            "max_tokens", 400
        ));
        String url = endpoint.replaceAll("/+$", "") + "/chat/completions";
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
            .header("api-key", key)
            .header("Content-Type", "application/json")
            .timeout(Duration.ofSeconds(45))
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build();
        HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() / 100 != 2) {
            throw new IOException("Azure AI returned HTTP " + response.statusCode());
        }
        JsonNode result = mapper.readTree(response.body());
        JsonNode content = result.path("choices").path(0).path("message").path("content");
        if (!content.isTextual()) {
            throw new IOException("Azure AI response was missing content");
        }
        return mapper.readTree(content.asText());
    }
}

