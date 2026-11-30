package com.smartbuying.agent.controller;

import com.smartbuying.agent.dto.AgentChatResponse;
import com.smartbuying.agent.dto.PurchaseIntent;
import com.smartbuying.agent.service.AgentService;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AgentController.class)
class AgentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AgentService agentService;

    @Test
    void shouldReturnChatResponseWhenRequestIsValid() throws Exception {
        // Arrange
        String message = "I need a laptop for software development.";
        String expectedResponse = "Here are some recommendations.";

        when(agentService.chat(message))
            .thenReturn(new AgentChatResponse(expectedResponse));

        // Act & Assert
        mockMvc.perform(post("/api/agent/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "message": "I need a laptop for software development."
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.response").value(expectedResponse));

        verify(agentService).chat(message);
        verifyNoMoreInteractions(agentService);
    }

    @Test
    void shouldReturnPurchaseIntentWhenRequestIsValid() throws Exception {
        // Arrange
        String message = "I need a laptop for development, with a budget of 5000 BRL.";

        PurchaseIntent expectedIntent = new PurchaseIntent(
            "laptop",
            "software development",
            new BigDecimal("5000"),
            "BRL"
        );

        when(agentService.extractPurchaseIntent(message))
            .thenReturn(expectedIntent);

        // Act & Assert
        mockMvc.perform(post("/api/agent/intent")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "message": "I need a laptop for development, with a budget of 5000 BRL."
                    }
                    """))
            .andExpect(status().isOk())
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.category").value("laptop"))
            .andExpect(jsonPath("$.purpose").value("software development"))
            .andExpect(jsonPath("$.budget").value(5000))
            .andExpect(jsonPath("$.currency").value("BRL"));

        verify(agentService).extractPurchaseIntent(message);
        verifyNoMoreInteractions(agentService);
    }

    @Test
    void shouldReturnBadRequestWhenChatMessageIsBlank() throws Exception {
        // Act & Assert
        mockMvc.perform(post("/api/agent/chat")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "message": "   "
                    }
                    """))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(agentService);
    }

    @Test
    void shouldReturnBadRequestWhenIntentMessageIsBlank() throws Exception {
        // Act & Assert
        mockMvc.perform(post("/api/agent/intent")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {
                        "message": ""
                    }
                    """))
            .andExpect(status().isBadRequest());

        verifyNoInteractions(agentService);
    }
}