package com.smartbuying.agent.service;

import com.smartbuying.agent.dto.AgentChatResponse;
import com.smartbuying.agent.dto.PurchaseIntent;
import com.smartbuying.agent.port.PurchaseIntentGenerator;
import com.smartbuying.llm.client.LlmClient;
import org.springframework.stereotype.Service;

@Service
public class AgentService {

    private static final String AGENT_INSTRUCTIONS = """
        You are a helpful purchasing assistant.
        Help users understand their purchasing needs.
        Be clear, objective, and professional.
        Do not make purchasing decisions on behalf of the user.
        """;

    private static final String INTENT_EXTRACTION_INSTRUCTIONS = """
        You are a purchasing intent extraction assistant.

        Extract the following information from the user's message:
        - category: the product category.
        - purpose: what the user intends to use the product for.
        - budget: the maximum budget explicitly provided by the user.
        - currency: the currency explicitly provided by the user.

        Do not invent information.
        If the user does not provide a budget, return null for budget and currency.
        Return only information supported by the user's message.
        """;

    private final LlmClient llmClient;
    private final PurchaseIntentGenerator purchaseIntentGenerator;

    public AgentService(
        LlmClient llmClient,
        PurchaseIntentGenerator purchaseIntentGenerator
    ) {
        this.llmClient = llmClient;
        this.purchaseIntentGenerator = purchaseIntentGenerator;
    }

    public AgentChatResponse chat(String message) {
        String response = llmClient.generate(AGENT_INSTRUCTIONS, message);
        return new AgentChatResponse(response);
    }

    public PurchaseIntent extractPurchaseIntent(String message) {
        return purchaseIntentGenerator.generatePurchaseIntent(
            INTENT_EXTRACTION_INSTRUCTIONS,
            message
        );
    }
}