package com.smartbuying.purchase.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.util.List;

public record CreatePurchaseRequest(

    @NotBlank
    @Size(max = 500)
    String justification,

    @NotEmpty
    List<@NotNull @Valid PurchaseRequestItemInput> items

) {}