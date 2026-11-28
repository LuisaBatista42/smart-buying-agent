package com.smartbuying.purchase.service;

import com.smartbuying.common.exception.InvalidPurchaseRequestException;
import com.smartbuying.common.exception.ProductNotFoundException;
import com.smartbuying.common.exception.ProductUnavailableException;
import com.smartbuying.common.exception.PurchaseRequestNotFoundException;
import com.smartbuying.product.entity.Product;
import com.smartbuying.product.repository.ProductRepository;
import com.smartbuying.purchase.dto.CreatePurchaseRequest;
import com.smartbuying.purchase.dto.PurchaseRequestItemInput;
import com.smartbuying.purchase.dto.PurchaseRequestResponse;
import com.smartbuying.purchase.entity.PurchaseRequest;
import com.smartbuying.purchase.entity.PurchaseRequestItem;
import com.smartbuying.purchase.entity.PurchaseRequestStatus;
import com.smartbuying.purchase.repository.PurchaseRequestRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PurchaseRequestServiceTest {

    @Mock
    private PurchaseRequestRepository purchaseRequestRepository;

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private PurchaseRequestService purchaseRequestService;

    private UUID productId;
    private Product product;

    @BeforeEach
    void setUp() {
        productId = UUID.randomUUID();
        product = createProduct(
            productId,
            "Monitor",
            new BigDecimal("1500.00"),
            "BRL",
            true
        );
    }

    // -------------------------
    // CREATE
    // -------------------------

    @Test
    void create_shouldCreatePurchaseRequestWithOneItem() {
        // Arrange
        CreatePurchaseRequest input = new CreatePurchaseRequest(
            "Equipment for development team",
            List.of(new PurchaseRequestItemInput(productId, 2))
        );

        when(productRepository.findById(productId))
            .thenReturn(Optional.of(product));

        when(purchaseRequestRepository.save(any(PurchaseRequest.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        PurchaseRequestResponse response =
            purchaseRequestService.create(input);

        // Assert
        assertEquals("Equipment for development team", response.justification());
        assertEquals(PurchaseRequestStatus.CREATED, response.status());
        assertEquals("BRL", response.currency());

        assertEquals(1, response.items().size());

        assertEquals(productId, response.items().get(0).productId());
        assertEquals("Monitor", response.items().get(0).productName());
        assertEquals(2, response.items().get(0).quantity());

        assertEquals(
            new BigDecimal("1500.00"),
            response.items().get(0).unitPrice()
        );

        assertEquals(
            new BigDecimal("3000.00"),
            response.totalAmount()
        );

        verify(productRepository).findById(productId);
        verify(purchaseRequestRepository).save(any(PurchaseRequest.class));
    }

    @Test
    void create_shouldCreatePurchaseRequestWithMultipleItems() {
        // Arrange
        UUID secondProductId = UUID.randomUUID();

        Product secondProduct = createProduct(
            secondProductId,
            "Keyboard",
            new BigDecimal("200.00"),
            "BRL",
            true
        );

        CreatePurchaseRequest input = new CreatePurchaseRequest(
            "Equipment for development team",
            List.of(
                new PurchaseRequestItemInput(productId, 2),
                new PurchaseRequestItemInput(secondProductId, 3)
            )
        );

        when(productRepository.findById(productId))
            .thenReturn(Optional.of(product));

        when(productRepository.findById(secondProductId))
            .thenReturn(Optional.of(secondProduct));

        when(purchaseRequestRepository.save(any(PurchaseRequest.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        PurchaseRequestResponse response =
            purchaseRequestService.create(input);

        // Assert
        assertEquals(2, response.items().size());

        assertEquals(
            new BigDecimal("3000.00"),
            response.items().get(0).totalPrice()
        );

        assertEquals(
            new BigDecimal("600.00"),
            response.items().get(1).totalPrice()
        );

        assertEquals(
            new BigDecimal("3600.00"),
            response.totalAmount()
        );

        verify(productRepository).findById(productId);
        verify(productRepository).findById(secondProductId);
        verify(purchaseRequestRepository).save(any(PurchaseRequest.class));
    }

    @Test
    void create_shouldPreserveProductPriceAtCreationTime() {
        // Arrange
        CreatePurchaseRequest input = new CreatePurchaseRequest(
            "Equipment purchase",
            List.of(new PurchaseRequestItemInput(productId, 2))
        );

        when(productRepository.findById(productId))
            .thenReturn(Optional.of(product));

        when(purchaseRequestRepository.save(any(PurchaseRequest.class)))
            .thenAnswer(invocation -> invocation.getArgument(0));

        // Act
        purchaseRequestService.create(input);

        ArgumentCaptor<PurchaseRequest> captor =
            ArgumentCaptor.forClass(PurchaseRequest.class);

        verify(purchaseRequestRepository).save(captor.capture());

        PurchaseRequest savedRequest = captor.getValue();

        // Assert
        assertEquals(
            new BigDecimal("1500.00"),
            savedRequest.getItems().get(0).getUnitPrice()
        );

        assertEquals(
            new BigDecimal("3000.00"),
            savedRequest.getItems().get(0).getTotalPrice()
        );
    }
        
    // -------------------------
    // BUSINESS RULES
    // -------------------------

    @Test
    void create_shouldThrowExceptionWhenProductDoesNotExist() {
        // Arrange
        CreatePurchaseRequest input = new CreatePurchaseRequest(
            "Equipment purchase",
            List.of(new PurchaseRequestItemInput(productId, 1))
        );

        when(productRepository.findById(productId))
            .thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
            ProductNotFoundException.class,
            () -> purchaseRequestService.create(input)
        );

        verify(purchaseRequestRepository, never())
            .save(any(PurchaseRequest.class));
    }

    @Test
    void create_shouldThrowExceptionWhenProductIsUnavailable() {
        // Arrange
        when(product.isAvailable()).thenReturn(false);

        CreatePurchaseRequest input = new CreatePurchaseRequest(
            "Equipment purchase",
            List.of(new PurchaseRequestItemInput(productId, 1))
        );

        when(productRepository.findById(productId))
            .thenReturn(Optional.of(product));

        // Act & Assert
        assertThrows(
            ProductUnavailableException.class,
            () -> purchaseRequestService.create(input)
        );

        verify(purchaseRequestRepository, never())
            .save(any(PurchaseRequest.class));
    }

    @Test
    void create_shouldThrowExceptionWhenProductsHaveDifferentCurrencies() {
        // Arrange
        UUID secondProductId = UUID.randomUUID();

        Product secondProduct = createProduct(
            secondProductId,
            "Keyboard",
            new BigDecimal("200.00"),
            "USD",
            true
        );

        CreatePurchaseRequest input = new CreatePurchaseRequest(
            "Equipment purchase",
            List.of(
                new PurchaseRequestItemInput(productId, 1),
                new PurchaseRequestItemInput(secondProductId, 1)
            )
        );

        when(productRepository.findById(productId))
            .thenReturn(Optional.of(product));

        when(productRepository.findById(secondProductId))
            .thenReturn(Optional.of(secondProduct));

        // Act & Assert
        assertThrows(
            InvalidPurchaseRequestException.class,
            () -> purchaseRequestService.create(input)
        );

        verify(purchaseRequestRepository, never())
            .save(any(PurchaseRequest.class));
    }

    // -------------------------
    // FIND BY ID
    // -------------------------

    @Test
    void findById_shouldReturnPurchaseRequestWhenItExists() {
        // Arrange
        UUID requestId = UUID.randomUUID();

        PurchaseRequest request = new PurchaseRequest();
        request.setJustification("Equipment purchase");
        request.setStatus(PurchaseRequestStatus.CREATED);
        request.setCurrency("BRL");

        PurchaseRequestItem item = new PurchaseRequestItem();
        item.setProduct(product);
        item.setQuantity(2);
        item.setUnitPrice(new BigDecimal("1500.00"));

        request.addItem(item);

        when(purchaseRequestRepository.findById(requestId))
            .thenReturn(Optional.of(request));

        // Act
        PurchaseRequestResponse response =
            purchaseRequestService.findById(requestId);

        // Assert
        assertEquals("Equipment purchase", response.justification());
        assertEquals(PurchaseRequestStatus.CREATED, response.status());
        assertEquals("BRL", response.currency());

        assertEquals(1, response.items().size());

        assertEquals(
            new BigDecimal("3000.00"),
            response.totalAmount()
        );

        verify(purchaseRequestRepository).findById(requestId);
    }

    @Test
    void findById_shouldThrowExceptionWhenRequestDoesNotExist() {
        // Arrange
        UUID requestId = UUID.randomUUID();

        when(purchaseRequestRepository.findById(requestId))
            .thenReturn(Optional.empty());

        // Act & Assert
        assertThrows(
            PurchaseRequestNotFoundException.class,
            () -> purchaseRequestService.findById(requestId)
        );

        verify(purchaseRequestRepository).findById(requestId);
    }

    // -------------------------
    // TEST HELPERS
    // -------------------------
    private Product createProduct(
        UUID id,
        String name,
        BigDecimal price,
        String currency,
        boolean available
    ) {
        Product product = mock(Product.class);

        lenient().when(product.getId()).thenReturn(id);
        lenient().when(product.getName()).thenReturn(name);
        lenient().when(product.getPrice()).thenReturn(price);
        lenient().when(product.getCurrency()).thenReturn(currency);
        lenient().when(product.isAvailable()).thenReturn(available);

        return product;
    }
}