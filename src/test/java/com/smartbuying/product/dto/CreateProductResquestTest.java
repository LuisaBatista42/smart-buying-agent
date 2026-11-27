package com.smartbuying.product.dto;

import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class CreateProductRequestTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        ValidatorFactory factory =
            Validation.buildDefaultValidatorFactory();

        validator = factory.getValidator();
    }

    @Test
    void shouldRejectNegativePrice() {

        CreateProductRequest request = new CreateProductRequest(
            "Dell Monitor 27",
            "27-inch 4K monitor",
            "Monitors",
            new BigDecimal("-100.00"),
            "BRL",
            true
        );

        var violations = validator.validate(request);

        assertFalse(violations.isEmpty());

        assertTrue(
            violations.stream()
                .anyMatch(v -> v.getPropertyPath().toString().equals("price"))
        );
    }
}