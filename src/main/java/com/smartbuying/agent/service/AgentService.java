package com.smartbuying.agent.service;

import com.smartbuying.agent.dto.AgentChatResponse;
import com.smartbuying.agent.dto.PurchaseIntent;
import com.smartbuying.agent.port.PurchaseIntentGenerator;
import com.smartbuying.agent.tool.ToolDispatcher;
import com.smartbuying.llm.client.AgentInteractionClient;
import com.smartbuying.llm.client.GeminiFunctionResult;
import com.smartbuying.llm.client.GeminiResponse;

import java.util.ArrayList;
import java.util.List;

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

    private final AgentInteractionClient interactionClient;
    private final PurchaseIntentGenerator purchaseIntentGenerator;
    private final ToolDispatcher toolDispatcher;

    private static final int MAX_TOOL_CALL_ITERATIONS = 5;

    public AgentService(
        AgentInteractionClient interactionClient,
        PurchaseIntentGenerator purchaseIntentGenerator,
        ToolDispatcher toolDispatcher
    ) {
        this.interactionClient = interactionClient;
        this.purchaseIntentGenerator = purchaseIntentGenerator;
        this.toolDispatcher = toolDispatcher;
    }

    public AgentChatResponse chat(String message) {
        GeminiResponse response = interactionClient.startInteraction(
            AGENT_INSTRUCTIONS,
            message
        );

        int iterations = 0;

        while (true) {
            if (response == null) {
                throw new IllegalStateException("Gemini returned an empty response");
            }

            List<GeminiResponse.FunctionCall> functionCalls =
                response.extractFunctionCalls();

            if (functionCalls.isEmpty()) {
                String text = response.extractText();

                if (text == null || text.isBlank()) {
                    throw new IllegalStateException(
                        "Gemini returned neither text nor function calls"
                    );
                }

                return new AgentChatResponse(text);
            }

            if (iterations >= MAX_TOOL_CALL_ITERATIONS) {
                throw new IllegalStateException(
                    "Maximum tool calling iterations exceeded"
                );
            }

            List<GeminiFunctionResult> functionResults = new ArrayList<>();

            for (GeminiResponse.FunctionCall functionCall : functionCalls) {
                Object result = toolDispatcher.dispatch(functionCall);

                functionResults.add(
                    new GeminiFunctionResult(
                        "function_result",
                        functionCall.name(),
                        functionCall.id(),
                        result
                    )
                );
            }

            if (response.id() == null || response.id().isBlank()) {
                throw new IllegalStateException(
                    "Gemini returned an invalid interaction ID"
                );
            }

            response = interactionClient.continueInteraction(
                response.id(),
                functionResults
            );

            iterations++;
        }
    }

    public PurchaseIntent extractPurchaseIntent(String message) {
        return purchaseIntentGenerator.generatePurchaseIntent(
            INTENT_EXTRACTION_INSTRUCTIONS,
            message
        );
    }
}