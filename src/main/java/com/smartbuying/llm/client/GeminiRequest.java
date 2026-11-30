package com.smartbuying.llm.client;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record GeminiRequest(
    String model,

    @JsonProperty("system_instruction")
    String systemInstruction,

    Object input,

    @JsonProperty("response_format")
    Map<String, Object> responseFormat,

    List<Map<String, Object>> tools,

    @JsonProperty("previous_interaction_id")
    String previousInteractionId
) {}