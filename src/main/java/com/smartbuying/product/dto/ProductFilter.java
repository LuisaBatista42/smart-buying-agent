package com.smartbuying.product.dto;

import java.math.BigDecimal;

public record ProductFilter(
    String name,
    String category,
    Boolean available,
    BigDecimal maxPrice
) {}