package com.smartbuying.purchase.controller;

import com.smartbuying.purchase.dto.CreatePurchaseRequest;
import com.smartbuying.purchase.dto.PurchaseRequestResponse;
import com.smartbuying.purchase.service.PurchaseRequestService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/purchase-requests")
public class PurchaseRequestController {

    private final PurchaseRequestService purchaseRequestService;

    public PurchaseRequestController(
        PurchaseRequestService purchaseRequestService
    ) {
        this.purchaseRequestService = purchaseRequestService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseRequestResponse create(
        @Valid @RequestBody CreatePurchaseRequest request
    ) {
        return purchaseRequestService.create(request);
    }

    @GetMapping("/{id}")
    public PurchaseRequestResponse findById(
        @PathVariable UUID id
    ) {
        return purchaseRequestService.findById(id);
    }
}