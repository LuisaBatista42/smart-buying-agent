package com.smartbuying.llm.client;

import org.junit.jupiter.api.Test;

import tools.jackson.databind.ObjectMapper;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GeminiResponseTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Test
    void shouldExtractFunctionCallFromResponse() throws Exception {
        String json = """
            {
                "id": "interaction-123",
                "status": "requires_action",
                "steps": [
                    {
                        "type": "function_call",
                        "id": "call-abc123",
                        "name": "search_products",
                        "arguments": {
                            "category": "LAPTOP",
                            "currency": "USD",
                            "maxPrice": 1500
                        }
                    }
                ]
            }
            """;

        GeminiResponse response = objectMapper.readValue(
            json,
            GeminiResponse.class
        );

        List<GeminiResponse.FunctionCall> calls =
            response.extractFunctionCalls();

        assertEquals(1, calls.size());

        GeminiResponse.FunctionCall call = calls.get(0);

        assertEquals("call-abc123", call.id());
        assertEquals("search_products", call.name());
        assertEquals("LAPTOP", call.arguments().get("category"));
        assertEquals("USD", call.arguments().get("currency"));
        assertEquals(1500, call.arguments().get("maxPrice"));
    }

    @Test
    void shouldReturnEmptyListWhenThereAreNoFunctionCalls() throws Exception {
        String json = """
            {
                "id": "interaction-123",
                "status": "completed",
                "steps": [
                    {
                        "type": "model_output",
                        "content": [
                            {
                                "type": "text",
                                "text": "Here are some recommendations."
                            }
                        ]
                    }
                ]
            }
            """;

        GeminiResponse response = objectMapper.readValue(
            json,
            GeminiResponse.class
        );

        assertTrue(response.extractFunctionCalls().isEmpty());
    }

    @Test
    void shouldExtractMultipleFunctionCalls() throws Exception {
        String json = """
            {
                "id": "interaction-123",
                "status": "requires_action",
                "steps": [
                    {
                        "type": "function_call",
                        "id": "call-1",
                        "name": "search_products",
                        "arguments": {
                            "category": "LAPTOP"
                        }
                    },
                    {
                        "type": "function_call",
                        "id": "call-2",
                        "name": "search_products",
                        "arguments": {
                            "category": "MONITOR"
                        }
                    }
                ]
            }
            """;

        GeminiResponse response = objectMapper.readValue(
            json,
            GeminiResponse.class
        );

        List<GeminiResponse.FunctionCall> calls =
            response.extractFunctionCalls();

        assertEquals(2, calls.size());
        assertEquals("call-1", calls.get(0).id());
        assertEquals("call-2", calls.get(1).id());
    }
}