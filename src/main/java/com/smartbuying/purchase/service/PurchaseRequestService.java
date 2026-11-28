package com.smartbuying.purchase.service;

import com.smartbuying.product.entity.Product;
import com.smartbuying.product.repository.ProductRepository;

import com.smartbuying.purchase.dto.*;
import com.smartbuying.purchase.entity.*;
import com.smartbuying.common.exception.*;

import com.smartbuying.purchase.repository.PurchaseRequestRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Service
public class PurchaseRequestService {

    private final PurchaseRequestRepository purchaseRequestRepository;
    private final ProductRepository productRepository;

    public PurchaseRequestService(
        PurchaseRequestRepository purchaseRequestRepository,
        ProductRepository productRepository
    ) {
        this.purchaseRequestRepository = purchaseRequestRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public PurchaseRequestResponse create(CreatePurchaseRequest request) {

        PurchaseRequest purchaseRequest = new PurchaseRequest();

        purchaseRequest.setJustification(request.justification());
        purchaseRequest.setStatus(PurchaseRequestStatus.CREATED);

        String currency = null;

        for (PurchaseRequestItemInput itemInput : request.items()) {

            Product product = productRepository.findById(itemInput.productId())
                .orElseThrow(() ->
                    new com.smartbuying.common.exception.ProductNotFoundException(
                        itemInput.productId()
                    )
                );

            if (!product.isAvailable()) {
                throw new ProductUnavailableException(product.getId());
            }

            if (currency == null) {
                currency = product.getCurrency();
            } else if (!currency.equals(product.getCurrency())) {
                throw new InvalidPurchaseRequestException(
                    "All products must have the same currency."
                );
            }

            PurchaseRequestItem item = new PurchaseRequestItem();

            item.setProduct(product);
            item.setQuantity(itemInput.quantity());
            item.setUnitPrice(product.getPrice());

            purchaseRequest.addItem(item);
        }

        purchaseRequest.setCurrency(currency);

        PurchaseRequest savedRequest =
            purchaseRequestRepository.save(purchaseRequest);

        return toResponse(savedRequest);
    }

    @Transactional(readOnly = true)
    public PurchaseRequestResponse findById(UUID id) {

        PurchaseRequest request = purchaseRequestRepository.findById(id)
            .orElseThrow(() ->
                new PurchaseRequestNotFoundException(id)
            );

        return toResponse(request);
    }

    private PurchaseRequestResponse toResponse(
        PurchaseRequest request
    ) {

        List<PurchaseRequestItemResponse> items =
            request.getItems().stream()
                .map(item -> new PurchaseRequestItemResponse(
                    item.getProduct().getId(),
                    item.getProduct().getName(),
                    item.getQuantity(),
                    item.getUnitPrice(),
                    item.getTotalPrice()
                ))
                .toList();

        BigDecimal totalAmount = items.stream()
            .map(PurchaseRequestItemResponse::totalPrice)
            .reduce(BigDecimal.ZERO, BigDecimal::add);

        return new PurchaseRequestResponse(
            request.getId(),
            request.getJustification(),
            request.getStatus(),
            items,
            totalAmount,
            request.getCurrency(),
            request.getCreatedAt(),
            request.getUpdatedAt()
        );
    }
}