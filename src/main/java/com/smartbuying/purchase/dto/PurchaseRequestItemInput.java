package com.smartbuying.purchase.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.util.UUID;

public record PurchaseRequestItemInput(

    @NotNull
    UUID productId,

    @NotNull
    @Positive
    Integer quantity

) {}