package com.smartbuying.product.service;

import com.smartbuying.common.exception.ProductNotFoundException;
import com.smartbuying.product.dto.CreateProductRequest;
import com.smartbuying.product.dto.ProductFilter;
import com.smartbuying.product.dto.ProductResponse;
import com.smartbuying.product.dto.UpdateProductRequest;
import com.smartbuying.product.entity.Product;
import com.smartbuying.product.repository.ProductRepository;
import com.smartbuying.product.specification.ProductSpecifications;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional
    public ProductResponse create(CreateProductRequest request) {

        Product product = new Product();

        product.setName(request.name());
        product.setDescription(request.description());
        product.setCategory(request.category());
        product.setPrice(request.price());
        product.setCurrency(request.currency());
        product.setAvailable(
            request.isAvailable() != null ? request.isAvailable() : true
        );
        Product savedProduct = productRepository.save(product);

        return toResponse(savedProduct);
    }

    @Transactional
    public ProductResponse update(UUID id, UpdateProductRequest request) {

        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ProductNotFoundException(id));

        product.setName(request.name());
        product.setDescription(request.description());
        product.setCategory(request.category());
        product.setPrice(request.price());
        product.setCurrency(request.currency());
        product.setAvailable(request.isAvailable());

        Product updatedProduct = productRepository.save(product);

        return toResponse(updatedProduct);
    }

    @Transactional 
    public void delete(UUID id) {

        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ProductNotFoundException(id));

        productRepository.delete(product);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> getProducts(ProductFilter filter) {

        return productRepository
            .findAll(ProductSpecifications.withFilters(filter))
            .stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(UUID id) {

        Product product = productRepository.findById(id)
            .orElseThrow(() -> new ProductNotFoundException(id));

        return toResponse(product);
    }

    private ProductResponse toResponse(Product product) {

        return new ProductResponse(
            product.getId(),
            product.getName(),
            product.getDescription(),
            product.getCategory(),
            product.getPrice(),
            product.getCurrency(),
            product.isAvailable(),
            product.getCreatedAt(),
            product.getUpdatedAt()
        );
    }
}