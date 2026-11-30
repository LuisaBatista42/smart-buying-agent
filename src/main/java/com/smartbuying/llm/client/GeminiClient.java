package com.smartbuying.llm.client;

import com.smartbuying.llm.config.GeminiProperties;
import com.smartbuying.agent.tool.ToolRegistry;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import com.smartbuying.agent.PurchaseIntentSchema;
import com.smartbuying.agent.dto.PurchaseIntent;
import com.smartbuying.agent.port.PurchaseIntentGenerator;

import java.util.List;
import java.util.Map;

@Component
public class GeminiClient implements LlmClient, PurchaseIntentGenerator, AgentInteractionClient {

    private static final String INTERACTIONS_ENDPOINT = "/interactions";

    private final ObjectMapper objectMapper;
    private final RestClient restClient;
    private final GeminiProperties properties;
    private final ToolRegistry toolRegistry;

    public GeminiClient(
        @Qualifier("geminiRestClient") RestClient restClient,
        GeminiProperties properties,
        ObjectMapper objectMapper,
        ToolRegistry toolRegistry
    ) {
        this.restClient = restClient;
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.toolRegistry = toolRegistry;
    }

    @Override
    public String generate(String instructions, String input) {
        GeminiRequest request = new GeminiRequest(
            properties.model(),
            instructions,
            input,
            null,
            getToolDeclarations(),
            null
        );

        GeminiResponse response = restClient.post()
            .uri(INTERACTIONS_ENDPOINT)
            .header("x-goog-api-key", properties.apiKey())
            .contentType(MediaType.APPLICATION_JSON)
            .body(request)
            .retrieve()
            .body(GeminiResponse.class);

        if (response == null) {
            throw new IllegalStateException("Gemini returned an empty response");
        }

        String generatedText = response.extractText();

        if (generatedText.isBlank()) {
            throw new IllegalStateException("Gemini returned no text content");
        }

        return generatedText;
    }

    @Override 
    public PurchaseIntent generatePurchaseIntent(String instructions, String input) {
        Map<String, Object> responseFormat = Map.of(
            "type", "text",
            "mime_type", "application/json",
            "schema", PurchaseIntentSchema.getSchema()
        );

        GeminiRequest request = new GeminiRequest(
            properties.model(),
            instructions,
            input,
            responseFormat,
            null,
            null
        );

        GeminiResponse response = restClient.post()
            .uri(INTERACTIONS_ENDPOINT)
            .header("x-goog-api-key", properties.apiKey())
            .contentType(MediaType.APPLICATION_JSON)
            .body(request)
            .retrieve()
            .body(GeminiResponse.class);

        if (response == null) {
            throw new IllegalStateException("Gemini returned an empty response");
        }

        String generatedText = response.extractText();

        if (generatedText.isBlank()) {
            throw new IllegalStateException("Gemini returned no text content");
        }

        try {
            return objectMapper.readValue(generatedText, PurchaseIntent.class);
        } catch (JacksonException exception) {
            throw new IllegalStateException(
                "Gemini returned an invalid PurchaseIntent JSON",
                exception
            );
        }
    }

    private List<Map<String, Object>> getToolDeclarations() {
        return toolRegistry.getAllTools().stream()
            .map(tool -> Map.<String, Object>of(
                "type", "function",
                "name", tool.getName(),
                "description", tool.getDescription(),
                "parameters", tool.getParametersSchema()
            ))
            .toList();
    }
    @Override
    public GeminiResponse continueInteraction(
        String previousInteractionId,
        List<GeminiFunctionResult> functionResults
    ) {
        GeminiRequest request = new GeminiRequest(
            properties.model(),
            null,
            functionResults,
            null,
            getToolDeclarations(),
            previousInteractionId
        );

        GeminiResponse response = restClient.post()
            .uri(INTERACTIONS_ENDPOINT)
            .header("x-goog-api-key", properties.apiKey())
            .contentType(MediaType.APPLICATION_JSON)
            .body(request)
            .retrieve()
            .body(GeminiResponse.class);

        if (response == null) {
            throw new IllegalStateException("Gemini returned an empty response");
        }

        return response;
    }

    @Override
    public GeminiResponse startInteraction(
        String instructions,
        String input
    ) {
        GeminiRequest request = new GeminiRequest(
            properties.model(),
            instructions,
            input,
            null,
            getToolDeclarations(),
            null
        );

        GeminiResponse response = restClient.post()
            .uri(INTERACTIONS_ENDPOINT)
            .header("x-goog-api-key", properties.apiKey())
            .contentType(MediaType.APPLICATION_JSON)
            .body(request)
            .retrieve()
            .body(GeminiResponse.class);

        if (response == null) {
            throw new IllegalStateException("Gemini returned an empty response");
        }

        return response;
    }
}