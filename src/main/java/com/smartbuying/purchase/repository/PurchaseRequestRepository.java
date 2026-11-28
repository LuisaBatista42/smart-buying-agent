package com.smartbuying.purchase.repository;

import com.smartbuying.purchase.entity.PurchaseRequest;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

public interface PurchaseRequestRepository
    extends JpaRepository<PurchaseRequest, UUID> {
}