package com.smartbuying.llm.client;

public interface LlmClient {

    String generate(String instructions, String input);
}