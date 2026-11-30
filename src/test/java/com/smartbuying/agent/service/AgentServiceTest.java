package com.smartbuying.agent.service;

import com.smartbuying.agent.dto.AgentChatResponse;
import com.smartbuying.agent.dto.PurchaseIntent;
import com.smartbuying.agent.port.PurchaseIntentGenerator;
import com.smartbuying.agent.tool.ToolDispatcher;
import com.smartbuying.llm.client.AgentInteractionClient;
import com.smartbuying.llm.client.GeminiFunctionResult;
import com.smartbuying.llm.client.GeminiResponse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class AgentServiceTest {

    private AgentInteractionClient interactionClient;
    private PurchaseIntentGenerator purchaseIntentGenerator;
    private ToolDispatcher toolDispatcher;
    private AgentService agentService;

    @BeforeEach
    void setUp() {
        interactionClient = mock(AgentInteractionClient.class);
        purchaseIntentGenerator = mock(PurchaseIntentGenerator.class);
        toolDispatcher = mock(ToolDispatcher.class);

        agentService = new AgentService(
            interactionClient,
            purchaseIntentGenerator,
            toolDispatcher
        );
    }

    @Test
    void shouldReturnChatResponseWhenLlmRespondsSuccessfully() {
        String message = "I need a laptop for software development.";
        String expectedResponse = "Here are some recommendations.";

        GeminiResponse geminiResponse = new GeminiResponse(
            "interaction-123",
            "completed",
            List.of(
                new GeminiResponse.Step(
                    "model_output",
                    List.of(
                        new GeminiResponse.Content("text", expectedResponse)
                    ),
                    null,
                    null,
                    null
                )
            )
        );

        when(interactionClient.startInteraction(anyString(), eq(message)))
            .thenReturn(geminiResponse);

        AgentChatResponse response = agentService.chat(message);

        assertNotNull(response);
        assertEquals(expectedResponse, response.response());

        verify(interactionClient).startInteraction(anyString(), eq(message));
        verifyNoInteractions(toolDispatcher);
        verifyNoInteractions(purchaseIntentGenerator);
    }

    @Test
    void shouldPropagateExceptionWhenLlmFails() {
        String message = "I need a laptop.";

        when(interactionClient.startInteraction(anyString(), eq(message)))
            .thenThrow(new RuntimeException("LLM service unavailable"));

        RuntimeException exception = assertThrows(
            RuntimeException.class,
            () -> agentService.chat(message)
        );

        assertEquals("LLM service unavailable", exception.getMessage());

        verify(interactionClient).startInteraction(anyString(), eq(message));
    }
        
    @Test
    void shouldReturnPurchaseIntentWhenGeneratorRespondsSuccessfully() {
        // Arrange
        String message = "I need a laptop for development, with a budget of 5000 BRL.";

        PurchaseIntent expectedIntent = new PurchaseIntent(
            "laptop",
            "software development",
            new BigDecimal("5000"),
            "BRL"
        );

        when(purchaseIntentGenerator.generatePurchaseIntent(anyString(), eq(message)))
            .thenReturn(expectedIntent);

        // Act
        PurchaseIntent result = agentService.extractPurchaseIntent(message);

        // Assert
        assertNotNull(result);
        assertEquals(expectedIntent, result);

        verify(purchaseIntentGenerator)
            .generatePurchaseIntent(anyString(), eq(message));

        verifyNoInteractions(interactionClient, toolDispatcher);
    }

    @Test
    void shouldPropagateExceptionWhenPurchaseIntentGeneratorFails() {
        // Arrange
        String message = "I need a laptop.";

        when(purchaseIntentGenerator.generatePurchaseIntent(anyString(), eq(message)))
            .thenThrow(new RuntimeException("Intent extraction failed"));

        // Act & Assert
        RuntimeException exception = assertThrows(
            RuntimeException.class,
            () -> agentService.extractPurchaseIntent(message)
        );

        assertEquals("Intent extraction failed", exception.getMessage());

        verify(purchaseIntentGenerator)
            .generatePurchaseIntent(anyString(), eq(message));
    }

    @Test
    void shouldExecuteToolAndReturnFinalResponse() {
        // Arrange
        String message = "Find me a laptop under 5000 BRL.";

        GeminiResponse initialResponse = new GeminiResponse(
            "interaction-123",
            "requires_action",
            List.of(
                new GeminiResponse.Step(
                    "function_call",
                    null,
                    "call-123",
                    "search_products",
                    Map.of(
                        "category", "laptop",
                        "currency", "BRL"
                    )
                )
            )
        );

        Map<String, Object> toolResult = Map.of(
            "products",
            List.of(
                Map.of(
                    "name", "ThinkPad X1",
                    "price", 4500
                )
            )
        );

        GeminiResponse finalResponse = new GeminiResponse(
            "interaction-456",
            "completed",
            List.of(
                new GeminiResponse.Step(
                    "model_output",
                    List.of(
                        new GeminiResponse.Content(
                            "text",
                            "I found a ThinkPad X1 for 4500 BRL."
                        )
                    ),
                    null,
                    null,
                    null
                )
            )
        );

        when(interactionClient.startInteraction(anyString(), eq(message)))
            .thenReturn(initialResponse);

        when(toolDispatcher.dispatch(any(GeminiResponse.FunctionCall.class)))
            .thenReturn(toolResult);

        when(interactionClient.continueInteraction(
            eq("interaction-123"),
            anyList()
        )).thenReturn(finalResponse);

        // Act
        AgentChatResponse response = agentService.chat(message);

        // Assert
        assertEquals(
            "I found a ThinkPad X1 for 4500 BRL.",
            response.response()
        );

        verify(interactionClient).startInteraction(anyString(), eq(message));

        verify(toolDispatcher).dispatch(argThat(call ->
            call.id().equals("call-123")
                && call.name().equals("search_products")
                && call.arguments().get("category").equals("laptop")
        ));

        verify(interactionClient).continueInteraction(
            eq("interaction-123"),
            argThat(results -> {
                if (results.size() != 1) {
                    return false;
                }

                GeminiFunctionResult result = results.get(0);

                return result.type().equals("function_result")
                    && result.name().equals("search_products")
                    && result.callId().equals("call-123")
                    && result.result().equals(toolResult);
            })
        );
    }

    @Test
    void shouldExecuteMultipleToolsAndReturnFinalResponse() {
        // Arrange
        String message = "Find laptops and monitors under 5000 BRL.";

        GeminiResponse initialResponse = new GeminiResponse(
            "interaction-123",
            "requires_action",
            List.of(
                new GeminiResponse.Step(
                    "function_call",
                    null,
                    "call-123",
                    "search_products",
                    Map.of("category", "laptop", "currency", "BRL")
                ),
                new GeminiResponse.Step(
                    "function_call",
                    null,
                    "call-456",
                    "search_products",
                    Map.of("category", "monitor", "currency", "BRL")
                )
            )
        );

        Map<String, Object> laptopResult = Map.of(
            "products",
            List.of(Map.of("name", "ThinkPad X1", "price", 4500))
        );

        Map<String, Object> monitorResult = Map.of(
            "products",
            List.of(Map.of("name", "Dell Monitor", "price", 1800))
        );

        GeminiResponse finalResponse = new GeminiResponse(
            "interaction-456",
            "completed",
            List.of(
                new GeminiResponse.Step(
                    "model_output",
                    List.of(
                        new GeminiResponse.Content(
                            "text",
                            "I found laptops and monitors for you."
                        )
                    ),
                    null,
                    null,
                    null
                )
            )
        );

        when(interactionClient.startInteraction(anyString(), eq(message)))
            .thenReturn(initialResponse);

        when(toolDispatcher.dispatch(any(GeminiResponse.FunctionCall.class)))
            .thenReturn(laptopResult, monitorResult);

        when(interactionClient.continueInteraction(
            eq("interaction-123"),
            anyList()
        )).thenReturn(finalResponse);

        // Act
        AgentChatResponse response = agentService.chat(message);

        // Assert
        assertEquals(
            "I found laptops and monitors for you.",
            response.response()
        );

        verify(toolDispatcher, times(2))
            .dispatch(any(GeminiResponse.FunctionCall.class));

        verify(interactionClient).continueInteraction(
            eq("interaction-123"),
            argThat(results -> {
                if (results.size() != 2) {
                    return false;
                }

                return results.get(0).callId().equals("call-123")
                    && results.get(0).result().equals(laptopResult)
                    && results.get(1).callId().equals("call-456")
                    && results.get(1).result().equals(monitorResult);
            })
        );
    }

    @Test
    void shouldExecuteToolsAcrossMultipleIterations() {
        // Arrange
        String message = "Find a laptop for software development.";

        GeminiResponse firstResponse = new GeminiResponse(
            "interaction-1",
            "requires_action",
            List.of(
                new GeminiResponse.Step(
                    "function_call",
                    null,
                    "call-1",
                    "search_products",
                    Map.of("category", "laptop", "currency", "BRL")
                )
            )
        );

        GeminiResponse secondResponse = new GeminiResponse(
            "interaction-2",
            "requires_action",
            List.of(
                new GeminiResponse.Step(
                    "function_call",
                    null,
                    "call-2",
                    "search_products",
                    Map.of(
                        "category", "laptop",
                        "currency", "BRL",
                        "maxPrice", 5000
                    )
                )
            )
        );

        GeminiResponse finalResponse = new GeminiResponse(
            "interaction-3",
            "completed",
            List.of(
                new GeminiResponse.Step(
                    "model_output",
                    List.of(
                        new GeminiResponse.Content(
                            "text",
                            "I found a suitable laptop for you."
                        )
                    ),
                    null,
                    null,
                    null
                )
            )
        );

        Map<String, Object> firstToolResult = Map.of(
            "products",
            List.of(Map.of("name", "Laptop A", "price", 6000))
        );

        Map<String, Object> secondToolResult = Map.of(
            "products",
            List.of(Map.of("name", "Laptop B", "price", 4500))
        );

        when(interactionClient.startInteraction(anyString(), eq(message)))
            .thenReturn(firstResponse);

        when(toolDispatcher.dispatch(any(GeminiResponse.FunctionCall.class)))
            .thenReturn(firstToolResult, secondToolResult);

        when(interactionClient.continueInteraction(
            eq("interaction-1"),
            anyList()
        )).thenReturn(secondResponse);

        when(interactionClient.continueInteraction(
            eq("interaction-2"),
            anyList()
        )).thenReturn(finalResponse);

        // Act
        AgentChatResponse response = agentService.chat(message);

        // Assert
        assertEquals(
            "I found a suitable laptop for you.",
            response.response()
        );

        verify(toolDispatcher, times(2))
            .dispatch(any(GeminiResponse.FunctionCall.class));

        verify(interactionClient).continueInteraction(
            eq("interaction-1"),
            argThat(results ->
                results.size() == 1
                    && results.get(0).callId().equals("call-1")
                    && results.get(0).result().equals(firstToolResult)
            )
        );

        verify(interactionClient).continueInteraction(
            eq("interaction-2"),
            argThat(results ->
                results.size() == 1
                    && results.get(0).callId().equals("call-2")
                    && results.get(0).result().equals(secondToolResult)
            )
        );
    }

    @Test
    void shouldThrowExceptionWhenMaximumToolCallingIterationsIsExceeded() {
        // Arrange
        String message = "Find a laptop for software development.";

        GeminiResponse functionCallResponse = new GeminiResponse(
            "interaction-123",
            "requires_action",
            List.of(
                new GeminiResponse.Step(
                    "function_call",
                    null,
                    "call-123",
                    "search_products",
                    Map.of("category", "laptop", "currency", "BRL")
                )
            )
        );

        when(interactionClient.startInteraction(anyString(), eq(message)))
            .thenReturn(functionCallResponse);

        when(toolDispatcher.dispatch(any(GeminiResponse.FunctionCall.class)))
            .thenReturn(Map.of("products", List.of()));

        when(interactionClient.continueInteraction(
            anyString(),
            anyList()
        )).thenReturn(functionCallResponse);

        // Act & Assert
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> agentService.chat(message)
        );

        assertEquals(
            "Maximum tool calling iterations exceeded",
            exception.getMessage()
        );

        verify(toolDispatcher, times(5))
            .dispatch(any(GeminiResponse.FunctionCall.class));

        verify(interactionClient, times(5))
            .continueInteraction(anyString(), anyList());
    }

    @Test
    void shouldThrowExceptionWhenGeminiReturnsNeitherTextNorFunctionCalls() {
        // Arrange
        String message = "Find me a laptop.";

        GeminiResponse emptyResponse = new GeminiResponse(
            "interaction-123",
            "completed",
            List.of()
        );

        when(interactionClient.startInteraction(anyString(), eq(message)))
            .thenReturn(emptyResponse);

        // Act & Assert
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> agentService.chat(message)
        );

        assertEquals(
            "Gemini returned neither text nor function calls",
            exception.getMessage()
        );

        verifyNoInteractions(toolDispatcher);
        verify(interactionClient, never())
            .continueInteraction(anyString(), anyList());
    }

    @Test
    void shouldThrowExceptionWhenInteractionIdIsMissing() {
        // Arrange
        String message = "Find me a laptop.";

        GeminiResponse responseWithoutId = new GeminiResponse(
            null,
            "requires_action",
            List.of(
                new GeminiResponse.Step(
                    "function_call",
                    null,
                    "call-123",
                    "search_products",
                    Map.of("category", "laptop", "currency", "BRL")
                )
            )
        );

        when(interactionClient.startInteraction(anyString(), eq(message)))
            .thenReturn(responseWithoutId);

        when(toolDispatcher.dispatch(any(GeminiResponse.FunctionCall.class)))
            .thenReturn(Map.of("products", List.of()));

        // Act & Assert
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> agentService.chat(message)
        );

        assertEquals(
            "Gemini returned an invalid interaction ID",
            exception.getMessage()
        );

        verify(interactionClient, never())
            .continueInteraction(anyString(), anyList());
    }

    @Test
    void shouldThrowExceptionWhenGeminiReturnsNullResponse() {
        // Arrange
        String message = "Find me a laptop.";

        when(interactionClient.startInteraction(anyString(), eq(message)))
            .thenReturn(null);

        // Act & Assert
        IllegalStateException exception = assertThrows(
            IllegalStateException.class,
            () -> agentService.chat(message)
        );

        assertEquals(
            "Gemini returned an empty response",
            exception.getMessage()
        );

        verifyNoInteractions(toolDispatcher);
        verify(interactionClient, never())
            .continueInteraction(anyString(), anyList());
    }

    @Test
    void shouldPropagateExceptionWhenToolExecutionFails() {
        // Arrange
        String message = "Find me a laptop.";

        GeminiResponse response = new GeminiResponse(
            "interaction-123",
            "requires_action",
            List.of(
                new GeminiResponse.Step(
                    "function_call",
                    null,
                    "call-123",
                    "search_products",
                    Map.of("category", "laptop", "currency", "BRL")
                )
            )
        );

        when(interactionClient.startInteraction(anyString(), eq(message)))
            .thenReturn(response);

        when(toolDispatcher.dispatch(any(GeminiResponse.FunctionCall.class)))
            .thenThrow(new IllegalArgumentException("Product search failed"));

        // Act & Assert
        IllegalArgumentException exception = assertThrows(
            IllegalArgumentException.class,
            () -> agentService.chat(message)
        );

        assertEquals("Product search failed", exception.getMessage());

        verify(interactionClient, never())
            .continueInteraction(anyString(), anyList());
    }



















}