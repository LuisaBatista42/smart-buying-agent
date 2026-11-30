package com.smartbuying.llm.client;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GeminiFunctionResult(
    String type,
    String name,

    @JsonProperty("call_id")
    String callId,

    Object result
) {}