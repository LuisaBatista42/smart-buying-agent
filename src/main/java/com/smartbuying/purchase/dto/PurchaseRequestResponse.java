package com.smartbuying.purchase.dto;

import com.smartbuying.purchase.entity.PurchaseRequestStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public record PurchaseRequestResponse(
    UUID id,
    String justification,
    PurchaseRequestStatus status,
    List<PurchaseRequestItemResponse> items,
    BigDecimal totalAmount,
    String currency,
    Instant createdAt,
    Instant updatedAt
) {}