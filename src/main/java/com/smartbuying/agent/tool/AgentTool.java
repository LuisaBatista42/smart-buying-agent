package com.smartbuying.agent.tool;

import java.util.Map;

public interface AgentTool {

    String getName();

    String getDescription();

    Map<String, Object> getParametersSchema();

    Object execute(Map<String, Object> arguments);
}