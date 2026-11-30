package com.smartbuying.llm.client;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@JsonIgnoreProperties(ignoreUnknown = true)
public record GeminiResponse(
    String id,
    String status,
    List<Step> steps
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Step(
        String type,
        List<Content> content,
        String id,
        String name,
        Map<String, Object> arguments
    ) {}

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Content(
        String type,
        String text
    ) {}

    public record FunctionCall(
        String id,
        String name,
        Map<String, Object> arguments
    ) {}

    public String extractText() {
        if (steps == null) {
            return "";
        }

        return steps.stream()
            .filter(step -> "model_output".equals(step.type()))
            .filter(step -> step.content() != null)
            .flatMap(step -> step.content().stream())
            .filter(content -> "text".equals(content.type()))
            .map(Content::text)
            .filter(Objects::nonNull)
            .collect(Collectors.joining("\n"));
    }

    public List<FunctionCall> extractFunctionCalls() {
        if (steps == null) {
            return List.of();
        }

        return steps.stream()
            .filter(step -> "function_call".equals(step.type()))
            .map(step -> new FunctionCall(
                step.id(),
                step.name(),
                step.arguments()
            ))
            .toList();
    }
}