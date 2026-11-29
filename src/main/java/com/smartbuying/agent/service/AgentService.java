package com.smartbuying.agent.service;

import com.smartbuying.agent.dto.AgentChatResponse;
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

    private final LlmClient llmClient;

    public AgentService(LlmClient llmClient) {
        this.llmClient = llmClient;
    }

    public AgentChatResponse chat(String message) {
        String response = llmClient.generate(
            AGENT_INSTRUCTIONS,
            message
        );

        return new AgentChatResponse(response);
    }
}