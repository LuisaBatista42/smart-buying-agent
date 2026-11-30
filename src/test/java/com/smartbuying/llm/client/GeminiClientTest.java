package com.smartbuying.llm.client;

import com.smartbuying.llm.config.GeminiProperties;
import com.smartbuying.agent.dto.PurchaseIntent;
import com.smartbuying.agent.tool.AgentTool;
import com.smartbuying.agent.tool.ToolRegistry;

import java.util.List;
import java.util.Map;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.ObjectMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class GeminiClientTest {

    private static final String BASE_URL = "https://generativelanguage.googleapis.com/v1beta";
    private static final String API_KEY = "test-api-key";
    private static final String MODEL = "gemini-3.5-flash-lite";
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

        AgentTool searchProductsTool = mock(AgentTool.class);

        when(searchProductsTool.getName()).thenReturn("search_products");
        when(searchProductsTool.getDescription())
            .thenReturn("Searches for products in the catalog.");
        when(searchProductsTool.getParametersSchema()).thenReturn(
            Map.of(
                "type", "object",
                "properties", Map.of(
                    "category", Map.of("type", "string"),
                    "currency", Map.of("type", "string")
                ),
                "required", List.of("category", "currency")
            )
        );

        ToolRegistry toolRegistry = new ToolRegistry(
            List.of(searchProductsTool)
        );

        geminiClient = new GeminiClient(
            restClient,
            properties,
            new ObjectMapper(),
            toolRegistry
        );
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
            .andExpect(jsonPath("$.tools[0].type").value("function"))
            .andExpect(jsonPath("$.tools[0].name").value("search_products"))
            .andExpect(jsonPath("$.tools[0].description")
                .value("Searches for products in the catalog."))
            .andExpect(jsonPath("$.tools[0].parameters.type").value("object"))
            .andExpect(jsonPath("$.tools[0].parameters.properties.category.type")
                .value("string"))
            .andExpect(jsonPath("$.tools[0].parameters.properties.currency.type")
                .value("string"))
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

    @Test
    void shouldReturnPurchaseIntentWhenGeminiReturnsValidJson() {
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
                                "text": "{\\"category\\":\\"LAPTOP\\",\\"purpose\\":\\"Software development\\",\\"budget\\":1500,\\"currency\\":\\"USD\\"}"
                            }
                        ]
                    }
                ]
            }
            """;

        mockServer.expect(requestTo(BASE_URL + "/interactions"))
            .andExpect(jsonPath("$.response_format.type").value("text"))
            .andExpect(jsonPath("$.response_format.mime_type").value("application/json"))
            .andExpect(jsonPath("$.response_format.schema.type").value("object"))
            .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        PurchaseIntent result = geminiClient.generatePurchaseIntent(
            "Extract the user's purchasing intent.",
            "I need a laptop for software development with a budget of $1500."
        );

        assertEquals("LAPTOP", result.category());
        assertEquals("Software development", result.purpose());
        assertEquals(new BigDecimal("1500"), result.budget());
        assertEquals("USD", result.currency());

        mockServer.verify();
    }

    @Test
    void shouldReturnPurchaseIntentWithNullBudgetWhenBudgetIsNotProvided() {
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
                                "text": "{\\"category\\":\\"LAPTOP\\",\\"purpose\\":\\"Software development\\",\\"budget\\":null,\\"currency\\":null}"
                            }
                        ]
                    }
                ]
            }
            """;

        mockServer.expect(requestTo(BASE_URL + "/interactions"))
            .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        PurchaseIntent result = geminiClient.generatePurchaseIntent(
            "Extract the user's purchasing intent.",
            "I need a laptop for software development."
        );

        assertEquals("LAPTOP", result.category());
        assertEquals("Software development", result.purpose());
        assertNull(result.budget());
        assertNull(result.currency());

        mockServer.verify();
    }

    @Test
    void shouldThrowExceptionWhenGeminiReturnsInvalidJson() {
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
                                "text": "{invalid json}"
                            }
                        ]
                    }
                ]
            }
            """;

        mockServer.expect(requestTo(BASE_URL + "/interactions"))
            .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        assertThrows(
            IllegalStateException.class,
            () -> geminiClient.generatePurchaseIntent(
                "Extract the user's purchasing intent.",
                "I need a laptop."
            )
        );

        mockServer.verify();
    }

    @Test
    void shouldPropagateExceptionWhenStructuredRequestReturnsTooManyRequests() {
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
            () -> geminiClient.generatePurchaseIntent(
                "Extract the user's purchasing intent.",
                "I need a laptop."
            )
        );

        mockServer.verify();
    }

    @Test
    void shouldContinueInteractionWithFunctionResult() {
        String responseBody = """
            {
                "id": "continued-interaction",
                "status": "completed",
                "steps": [
                    {
                        "type": "model_output",
                        "content": [
                            {
                                "type": "text",
                                "text": "I found three laptops matching your requirements."
                            }
                        ]
                    }
                ]
            }
            """;

        Map<String, Object> result = Map.of(
            "products",
            List.of(
                Map.of(
                    "name", "ThinkPad X1",
                    "price", 1500
                )
            )
        );

        GeminiFunctionResult functionResult = new GeminiFunctionResult(
            "function_result",
            "search_products",
            "call-123",
            result
        );

        mockServer.expect(requestTo(BASE_URL + "/interactions"))
            .andExpect(header("x-goog-api-key", API_KEY))
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.model").value(MODEL))
            .andExpect(jsonPath("$.previous_interaction_id")
                .value("previous-interaction"))
            .andExpect(jsonPath("$.input[0].type").value("function_result"))
            .andExpect(jsonPath("$.input[0].name").value("search_products"))
            .andExpect(jsonPath("$.input[0].call_id").value("call-123"))
            .andExpect(jsonPath("$.input[0].result.products[0].name")
                .value("ThinkPad X1"))
            .andExpect(jsonPath("$.tools[0].name").value("search_products"))
            .andRespond(withSuccess(responseBody, MediaType.APPLICATION_JSON));

        GeminiResponse response = geminiClient.continueInteraction(
            "previous-interaction",
            List.of(functionResult)
        );

        assertEquals("continued-interaction", response.id());
        assertEquals(
            "I found three laptops matching your requirements.",
            response.extractText()
        );

        mockServer.verify();
    }

    @Test
    void shouldThrowExceptionWhenContinuedInteractionReturnsEmptyResponse() {
        GeminiFunctionResult functionResult = new GeminiFunctionResult(
            "function_result",
            "search_products",
            "call-123",
            Map.of("products", List.of())
        );

        mockServer.expect(requestTo(BASE_URL + "/interactions"))
            .andRespond(withSuccess("", MediaType.APPLICATION_JSON));

        assertThrows(
            IllegalStateException.class,
        () -> geminiClient.continueInteraction(
            "previous-interaction",
            List.of(functionResult)
        )
        );

        mockServer.verify();
    }
}