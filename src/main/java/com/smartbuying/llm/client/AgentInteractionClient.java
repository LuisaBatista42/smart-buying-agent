package com.smartbuying.llm.client;

import java.util.List;

public interface AgentInteractionClient {

    GeminiResponse startInteraction(
        String instructions,
        String input
    );

    GeminiResponse continueInteraction(
        String previousInteractionId,
        List<GeminiFunctionResult> functionResults
    );
}