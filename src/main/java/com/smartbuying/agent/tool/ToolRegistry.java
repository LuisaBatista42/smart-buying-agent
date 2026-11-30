package com.smartbuying.agent.tool;

import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
public class ToolRegistry {

    private final Map<String, AgentTool> tools;

    public ToolRegistry(List<AgentTool> availableTools) {
        Map<String, AgentTool> registeredTools = new HashMap<>();

        for (AgentTool tool : availableTools) {
            AgentTool existingTool = registeredTools.putIfAbsent(
                tool.getName(),
                tool
            );

            if (existingTool != null) {
                throw new IllegalStateException(
                    "Duplicate tool name: " + tool.getName()
                );
            }
        }

        this.tools = Map.copyOf(registeredTools);
    }

    public Optional<AgentTool> findTool(String name) {
        return Optional.ofNullable(tools.get(name));
    }

    public Collection<AgentTool> getAllTools() {
        return tools.values();
    }
}