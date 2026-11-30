package com.smartbuying.agent.service;

import com.smartbuying.agent.dto.AgentChatResponse;
import com.smartbuying.agent.dto.PurchaseIntent;
import com.smartbuying.agent.port.PurchaseIntentGenerator;
import com.smartbuying.llm.client.LlmClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

class AgentServiceTest {

    private LlmClient llmClient;
    private PurchaseIntentGenerator purchaseIntentGenerator;
    private AgentService agentService;

    @BeforeEach
    void setUp() {
        llmClient = mock(LlmClient.class);
        purchaseIntentGenerator = mock(PurchaseIntentGenerator.class);

        agentService = new AgentService(
            llmClient,
            purchaseIntentGenerator
        );
    }

    @Test
    void shouldReturnChatResponseWhenLlmRespondsSuccessfully() {
        // Arrange
        String message = "I need a laptop for software development.";
        String expectedResponse = "Here are some recommendations.";

        when(llmClient.generate(anyString(), eq(message)))
            .thenReturn(expectedResponse);

        // Act
        AgentChatResponse response = agentService.chat(message);

        // Assert
        assertNotNull(response);
        assertEquals(expectedResponse, response.response());

        verify(llmClient).generate(anyString(), eq(message));
        verifyNoInteractions(purchaseIntentGenerator);
    }

    @Test
    void shouldPropagateExceptionWhenLlmFails() {
        // Arrange
        String message = "I need a laptop.";

        when(llmClient.generate(anyString(), eq(message)))
            .thenThrow(new RuntimeException("LLM service unavailable"));

        // Act & Assert
        RuntimeException exception = assertThrows(
            RuntimeException.class,
            () -> agentService.chat(message)
        );

        assertEquals("LLM service unavailable", exception.getMessage());

        verify(llmClient).generate(anyString(), eq(message));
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

        verifyNoInteractions(llmClient);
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
}