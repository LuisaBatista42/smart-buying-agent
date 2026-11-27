package com.smartbuying.product.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

public record ProductResponse(
    UUID id,
    String name,
    String description,
    String category,
    BigDecimal price,
    String currency,
    boolean available,
    Instant createdAt,
    Instant updatedAt
) {}