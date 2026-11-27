package com.smartbuying.product.service;

import com.smartbuying.common.exception.ProductNotFoundException;
import com.smartbuying.product.dto.CreateProductRequest;
import com.smartbuying.product.dto.ProductResponse;
import com.smartbuying.product.dto.UpdateProductRequest;
import com.smartbuying.product.entity.Product;
import com.smartbuying.product.repository.ProductRepository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    @Test
    void shouldCreateProductSuccessfully() {

        CreateProductRequest request = new CreateProductRequest(
            "Dell Monitor 27",
            "27-inch 4K monitor",
            "Monitors",
            new BigDecimal("1450.00"),
            "BRL",
            true
        );

        when(productRepository.save(any(Product.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response = productService.create(request);

        assertNotNull(response);
        assertEquals("Dell Monitor 27", response.name());
        assertEquals("Monitors", response.category());
        assertEquals(new BigDecimal("1450.00"), response.price());
        assertEquals("BRL", response.currency());
        assertTrue(response.available());

        verify(productRepository).save(any(Product.class));
    }

    @Test
    void shouldThrowExceptionWhenProductDoesNotExist() {

        UUID productId = UUID.randomUUID();

        when(productRepository.findById(productId))
            .thenReturn(Optional.empty());

        assertThrows(
            ProductNotFoundException.class,
            () -> productService.findById(productId)
        );

        verify(productRepository).findById(productId);
    }

    @Test
    void shouldUpdateProductSuccessfully() {

        UUID productId = UUID.randomUUID();

        Product product = new Product();
        product.setName("Old Monitor");
        product.setCategory("Monitors");
        product.setPrice(new BigDecimal("1200.00"));
        product.setCurrency("BRL");
        product.setAvailable(true);

        UpdateProductRequest request = new UpdateProductRequest(
            "Dell Monitor 27",
            "27-inch 4K monitor",
            "Monitors",
            new BigDecimal("1450.00"),
            "BRL",
            true
        );

        when(productRepository.findById(productId))
            .thenReturn(Optional.of(product));

        when(productRepository.save(any(Product.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response = productService.update(productId, request);

        assertEquals("Dell Monitor 27", response.name());
        assertEquals(new BigDecimal("1450.00"), response.price());

        verify(productRepository).findById(productId);
        verify(productRepository).save(product);
    }

    @Test
    void shouldDeleteProductSuccessfully() {

        UUID productId = UUID.randomUUID();

        Product product = new Product();
        product.setName("Dell Monitor 27");
        product.setCategory("Monitors");
        product.setPrice(new BigDecimal("1450.00"));
        product.setCurrency("BRL");
        product.setAvailable(true);

        when(productRepository.findById(productId))
            .thenReturn(Optional.of(product));

        productService.delete(productId);

        verify(productRepository).findById(productId);
        verify(productRepository).delete(product);
    }

    @Test
    void shouldThrowExceptionWhenDeletingNonexistentProduct() {

        UUID productId = UUID.randomUUID();

        when(productRepository.findById(productId))
            .thenReturn(Optional.empty());

        assertThrows(
            ProductNotFoundException.class,
            () -> productService.delete(productId)
        );

        verify(productRepository, never()).delete(any(Product.class));
    }
}