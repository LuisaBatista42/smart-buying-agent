package com.smartbuying.product.repository;

import com.smartbuying.product.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

public interface ProductRepository extends JpaRepository<Product, UUID>, JpaSpecificationExecutor<Product> {
    @Query("""
        SELECT p FROM Product p
        WHERE (:name IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :name, '%')))
        AND (:category IS NULL OR LOWER(p.category) = LOWER(:category))
        AND (:available IS NULL OR p.available = :available)
        AND (:maxPrice IS NULL OR p.price <= :maxPrice)
    """)
    List<Product> search(
        @Param("name") String name,
        @Param("category") String category,
        @Param("available") Boolean available,
        @Param("maxPrice") BigDecimal maxPrice
    );
}