package com.smartbuying.llm.client;

import com.smartbuying.llm.config.GeminiProperties;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
public class GeminiClient implements LlmClient {

    private static final String INTERACTIONS_ENDPOINT = "/interactions";

    private final RestClient restClient;
    private final GeminiProperties properties;

    public GeminiClient(
        @Qualifier("geminiRestClient") RestClient restClient,
        GeminiProperties properties
    ) {
        this.restClient = restClient;
        this.properties = properties;
    }

    @Override
    public String generate(String instructions, String input) {
        GeminiRequest request = new GeminiRequest(
            properties.model(),
            instructions,
            input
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
}