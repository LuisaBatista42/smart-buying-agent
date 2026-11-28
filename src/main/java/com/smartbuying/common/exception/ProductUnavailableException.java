package com.smartbuying.common.exception;

import java.util.UUID;

public class ProductUnavailableException extends RuntimeException {

    public ProductUnavailableException(UUID productId) {
        super("Product is unavailable: " + productId);
    }
}