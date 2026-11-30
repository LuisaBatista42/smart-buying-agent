package com.smartbuying.agent.tool;

import com.smartbuying.llm.client.GeminiResponse;
import org.springframework.stereotype.Component;

@Component
public class ToolDispatcher {

    private final ToolRegistry toolRegistry;

    public ToolDispatcher(ToolRegistry toolRegistry) {
        this.toolRegistry = toolRegistry;
    }

    public Object dispatch(GeminiResponse.FunctionCall functionCall) {
        if (functionCall == null) {
            throw new IllegalArgumentException(
                "Function call cannot be null"
            );
        }

        if (functionCall.id() == null || functionCall.id().isBlank()) {
            throw new IllegalArgumentException(
                "Function call ID cannot be null or blank"
            );
        }

        if (functionCall.name() == null || functionCall.name().isBlank()) {
            throw new IllegalArgumentException(
                "Function call name cannot be null or blank"
            );
        }

        if (functionCall.arguments() == null) {
            throw new IllegalArgumentException(
                "Function call arguments cannot be null"
            );
        }

        AgentTool tool = toolRegistry.findTool(functionCall.name())
            .orElseThrow(() -> new IllegalArgumentException(
                "Unknown tool: " + functionCall.name()
            ));

        return tool.execute(functionCall.arguments());
    }
}