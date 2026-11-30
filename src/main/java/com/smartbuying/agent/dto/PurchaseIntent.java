package com.smartbuying.agent.dto;

import java.math.BigDecimal;

public record PurchaseIntent(
    String category,
    String purpose,
    BigDecimal budget,
    String currency
) {}