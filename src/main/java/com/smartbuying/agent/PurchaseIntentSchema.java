package com.smartbuying.agent;

import java.util.List;
import java.util.Map;

public final class PurchaseIntentSchema {

    private PurchaseIntentSchema() {}

    public static Map<String, Object> getSchema() {
        return Map.of(
            "type", "object",
            "properties", Map.of(
                "category", Map.of(
                    "type", "string",
                    "description", "The category of the product the user wants to buy."
                ),
                "purpose", Map.of(
                    "type", "string",
                    "description", "The user's intended use for the product."
                ),
                "budget", Map.of(
                    "type", List.of("number", "null"),
                    "description", "The user's maximum budget, or null if not provided."
                ),
                "currency", Map.of(
                    "type", List.of("string", "null"),
                    "description", "The currency of the budget, or null if not provided."
                )
            ),
            "required", List.of(
                "category",
                "purpose",
                "budget",
                "currency"
            ),
            "additionalProperties", false
        );
    }
}