package com.smartbuying.agent.dto;

import jakarta.validation.constraints.NotBlank;

public record AgentChatRequest(
    @NotBlank String message
) {
}