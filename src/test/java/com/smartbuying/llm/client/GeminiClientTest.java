package com.smartbuying.llm.client;

import com.smartbuying.llm.config.GeminiProperties;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GeminiClientTest {

    private static final String BASE_URL = "https://generativelanguage.googleapis.com/v1beta";
    private static final String API_KEY = "test-api-key";
    private static final String MODEL = "gemini-3.8-flash";

    private GeminiClient geminiClient;
    private MockRestServiceServer mockServer;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder()
            .baseUrl(BASE_URL);

        mockServer = MockRestServiceServer.bindTo(builder).build();

        RestClient restClient = builder.build();

        GeminiProperties properties = new GeminiProperties(
            BASE_URL,
            API_KEY,
            MODEL
        );

        geminiClient = new GeminiClient(restClient, properties);
    }

    @Test
    void shouldReturnGeneratedTextWhenGeminiRespondsSuccessfully() {
        String responseBody = """
            {
                "id": "test-interaction",
                "status": "completed",
                "steps": [
                    {
                        "type": "model_output",
                        "content": [
                            {
                                "type": "text",
                                "text": "You should consider a laptop with 32GB RAM."
                            }
                        ]
                    }
                ]
            }
            """;

        mockServer.expect(requestTo(BASE_URL + "/interactions"))
            .andExpect(header("x-goog-api-key", API_KEY))
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.model").value(MODEL))
            .andExpect(jsonPath("$.system_instruction").value("You are a purchasing assistant."))
            .andExpect(jsonPath("$.input").value("I need a laptop."))
            .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        String result = geminiClient.generate(
            "You are a purchasing assistant.",
            "I need a laptop."
        );

        assertEquals(
            "You should consider a laptop with 32GB RAM.",
            result
        );

        mockServer.verify();
    }

    @Test
    void shouldThrowExceptionWhenGeminiReturnsEmptyResponse() {
        mockServer.expect(requestTo(BASE_URL + "/interactions"))
            .andRespond(withSuccess("", MediaType.APPLICATION_JSON));

        assertThrows(
            IllegalStateException.class,
            () -> geminiClient.generate("Instructions", "Input")
        );

        mockServer.verify();
    }

    @Test
    void shouldThrowExceptionWhenGeminiReturnsNoTextContent() {
        String responseBody = """
            {
                "id": "test-interaction",
                "status": "completed",
                "steps": [
                    {
                        "type": "model_output",
                        "content": []
                    }
                ]
            }
            """;

        mockServer.expect(requestTo(BASE_URL + "/interactions"))
            .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        assertThrows(
            IllegalStateException.class,
            () -> geminiClient.generate("Instructions", "Input")
        );

        mockServer.verify();
    }

    @Test
    void shouldPropagateExceptionWhenGeminiReturnsTooManyRequests() {
        mockServer.expect(requestTo(BASE_URL + "/interactions"))
            .andRespond(
                withStatus(HttpStatus.TOO_MANY_REQUESTS)
                    .contentType(MediaType.APPLICATION_JSON)
                    .body("""
                        {
                            "error": {
                                "code": "too_many_requests",
                                "message": "Rate limit exceeded"
                            }
                        }
                        """)
            );

        assertThrows(
            HttpClientErrorException.TooManyRequests.class,
            () -> geminiClient.generate("Instructions", "Input")
        );

        mockServer.verify();
    }
}