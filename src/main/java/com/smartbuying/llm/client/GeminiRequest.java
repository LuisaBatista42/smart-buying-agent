package com.smartbuying.llm.client;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GeminiRequest(
    String model,

    @JsonProperty("system_instruction")
    String systemInstruction,

    String input
) {}