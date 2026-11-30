package com.smartbuying.agent.tool;

import com.smartbuying.product.dto.ProductFilter;
import com.smartbuying.product.service.ProductService;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Component
public class SearchProductsTool implements AgentTool {

    private final ProductService productService;

    public SearchProductsTool(ProductService productService) {
        this.productService = productService;
    }

    @Override
    public String getName() {
        return "search_products";
    }

    @Override
    public String getDescription() {
        return "Searches for products in the catalog using category, "
            + "maximum price, currency and availability filters.";
    }

    @Override
    public Map<String, Object> getParametersSchema() {
        return Map.of(
            "type", "object",
            "properties", Map.of(
                "category", Map.of(
                    "type", "string",
                    "description", "The category of products to search for."
                ),
                "maxPrice", Map.of(
                    "type", "number",
                    "description", "The maximum product price."
                ),
                "currency", Map.of(
                    "type", "string",
                    "description", "The currency code, such as USD or BRL."
                ),
                "available", Map.of(
                    "type", "boolean",
                    "description", "Whether to search only available products."
                )
            ),
            "required", List.of("category", "currency"),
            "additionalProperties", false
        );
    }

    @Override
    public Object execute(Map<String, Object> arguments) {

        String category = (String) arguments.get("category");
        String currency = ((String) arguments.get("currency"))
            .toUpperCase(Locale.ROOT);

        BigDecimal maxPrice = arguments.get("maxPrice") != null
            ? new BigDecimal(arguments.get("maxPrice").toString())
            : null;

        Boolean available = arguments.get("available") != null
            ? (Boolean) arguments.get("available")
            : true;

        ProductFilter filter = new ProductFilter(
            null,
            category,
            available,
            maxPrice
        );

        return productService.getProducts(filter)
            .stream()
            .filter(product -> currency.equalsIgnoreCase(product.currency()))
            .toList();
    }
}