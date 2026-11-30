package com.smartbuying.agent.tool;

import com.smartbuying.product.dto.ProductFilter;
import com.smartbuying.product.dto.ProductResponse;
import com.smartbuying.product.service.ProductService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class SearchProductsToolTest {

    private ProductService productService;
    private SearchProductsTool searchProductsTool;

    @BeforeEach
    void setUp() {
        productService = mock(ProductService.class);
        searchProductsTool = new SearchProductsTool(productService);
    }

    @Test
    void shouldSearchProductsByCategoryAndCurrency() {
        // Arrange
        Map<String, Object> arguments = Map.of(
            "category", "laptop",
            "currency", "USD"
        );

        ProductResponse laptop = createProduct(
            "Development Laptop",
            "laptop",
            "1500.00",
            "USD",
            true
        );

        ProductResponse phone = createProduct(
            "Smartphone",
            "smartphone",
            "800.00",
            "USD",
            true
        );

        when(productService.getProducts(any(ProductFilter.class)))
            .thenReturn(List.of(laptop, phone));

        // Act
        List<?> result = (List<?>) searchProductsTool.execute(arguments);

        // Assert
        assertEquals(2, result.size());
        assertTrue(result.contains(laptop));
        assertTrue(result.contains(phone));

        ArgumentCaptor<ProductFilter> filterCaptor =
            ArgumentCaptor.forClass(ProductFilter.class);

        verify(productService).getProducts(filterCaptor.capture());

        ProductFilter filter = filterCaptor.getValue();

        assertEquals("laptop", filter.category());
        assertNull(filter.maxPrice());
        assertEquals(true, filter.available());
    }

    @Test
    void shouldApplyMaximumPriceFilter() {
        // Arrange
        Map<String, Object> arguments = Map.of(
            "category", "laptop",
            "currency", "USD",
            "maxPrice", 1500
        );

        when(productService.getProducts(any(ProductFilter.class)))
            .thenReturn(List.of());

        // Act
        searchProductsTool.execute(arguments);

        // Assert
        ArgumentCaptor<ProductFilter> filterCaptor =
            ArgumentCaptor.forClass(ProductFilter.class);

        verify(productService).getProducts(filterCaptor.capture());

        assertEquals(
            new BigDecimal("1500"),
            filterCaptor.getValue().maxPrice()
        );
    }

    @Test
    void shouldSearchOnlyAvailableProductsByDefault() {
        // Arrange
        Map<String, Object> arguments = Map.of(
            "category", "laptop",
            "currency", "USD"
        );

        when(productService.getProducts(any(ProductFilter.class)))
            .thenReturn(List.of());

        // Act
        searchProductsTool.execute(arguments);

        // Assert
        ArgumentCaptor<ProductFilter> filterCaptor =
            ArgumentCaptor.forClass(ProductFilter.class);

        verify(productService).getProducts(filterCaptor.capture());

        assertEquals(true, filterCaptor.getValue().available());
    }

    @Test
    void shouldUseProvidedAvailabilityFilter() {
        // Arrange
        Map<String, Object> arguments = Map.of(
            "category", "laptop",
            "currency", "USD",
            "available", false
        );

        when(productService.getProducts(any(ProductFilter.class)))
            .thenReturn(List.of());

        // Act
        searchProductsTool.execute(arguments);

        // Assert
        ArgumentCaptor<ProductFilter> filterCaptor =
            ArgumentCaptor.forClass(ProductFilter.class);

        verify(productService).getProducts(filterCaptor.capture());

        assertEquals(false, filterCaptor.getValue().available());
    }

    @Test
    void shouldExcludeProductsWithDifferentCurrency() {
        // Arrange
        Map<String, Object> arguments = Map.of(
            "category", "laptop",
            "currency", "USD"
        );

        ProductResponse usdProduct = createProduct(
            "Laptop USD",
            "laptop",
            "1200.00",
            "USD",
            true
        );

        ProductResponse brlProduct = createProduct(
            "Laptop BRL",
            "laptop",
            "6000.00",
            "BRL",
            true
        );

        when(productService.getProducts(any(ProductFilter.class)))
            .thenReturn(List.of(usdProduct, brlProduct));

        // Act
        List<?> result = (List<?>) searchProductsTool.execute(arguments);

        // Assert
        assertEquals(1, result.size());
        assertTrue(result.contains(usdProduct));
        assertFalse(result.contains(brlProduct));
    }

    @Test
    void shouldNormalizeCurrencyToUppercase() {
        // Arrange
        Map<String, Object> arguments = Map.of(
            "category", "laptop",
            "currency", "usd"
        );

        ProductResponse product = createProduct(
            "Development Laptop",
            "laptop",
            "1500.00",
            "USD",
            true
        );

        when(productService.getProducts(any(ProductFilter.class)))
            .thenReturn(List.of(product));

        // Act
        List<?> result = (List<?>) searchProductsTool.execute(arguments);

        // Assert
        assertEquals(1, result.size());
        assertTrue(result.contains(product));
    }

    private ProductResponse createProduct(
        String name,
        String category,
        String price,
        String currency,
        boolean available
    ) {
        Instant now = Instant.now();

        return new ProductResponse(
            UUID.randomUUID(),
            name,
            "Test product",
            category,
            new BigDecimal(price),
            currency,
            available,
            now,
            now
        );
    }
}