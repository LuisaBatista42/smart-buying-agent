package com.smartbuying.purchase.dto;

import java.math.BigDecimal;
import java.util.UUID;

public record PurchaseRequestItemResponse(
    UUID productId,
    String productName,
    Integer quantity,
    BigDecimal unitPrice,
    BigDecimal totalPrice
) {}