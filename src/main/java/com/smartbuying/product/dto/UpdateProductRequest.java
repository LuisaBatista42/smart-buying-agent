package com.smartbuying.product.dto;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record UpdateProductRequest (
    @NotBlank
    @Size(max = 150)
    String name,

    @Size(max = 500)
    String description,

    @NotBlank
    @Size(max = 80)
    String category,

    @DecimalMin(value = "0.01")
    @Digits(integer = 10, fraction = 2)
    BigDecimal price,

    @NotBlank
    @Size(max = 3)
    String currency,

    boolean isAvailable
) {}
