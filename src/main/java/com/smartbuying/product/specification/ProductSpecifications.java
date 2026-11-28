package com.smartbuying.product.specification;

import com.smartbuying.product.dto.ProductFilter;
import com.smartbuying.product.entity.Product;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.Predicate;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ProductSpecifications {

    public static Specification<Product> withFilters(ProductFilter filter) {

        return (root, query, criteriaBuilder) -> {

            List<Predicate> predicates = new ArrayList<>();

            if (filter.name() != null && !filter.name().isBlank()) {
                predicates.add(
                    criteriaBuilder.like(
                        criteriaBuilder.lower(root.get("name")),
                        "%" + filter.name().trim().toLowerCase(Locale.ROOT) + "%"
                    )
                );
            }

            if (filter.category() != null && !filter.category().isBlank()) {
                predicates.add(
                    criteriaBuilder.equal(
                        criteriaBuilder.lower(root.get("category")),
                        filter.category().trim().toLowerCase(Locale.ROOT)
                    )
                );
            }

            if (filter.available() != null) {
                predicates.add(
                    criteriaBuilder.equal(
                        root.get("available"),
                        filter.available()
                    )
                );
            }

            if (filter.maxPrice() != null) {
                predicates.add(
                    criteriaBuilder.lessThanOrEqualTo(
                        root.get("price"),
                        filter.maxPrice()
                    )
                );
            }

            return criteriaBuilder.and(
                predicates.toArray(new Predicate[0])
            );
        };
    }
}