package com.example.digitalmarketplace.dto.response;

import com.example.digitalmarketplace.entity.DigitalProduct;
import java.math.BigDecimal;

public record ProductResponse(Long id, String name, String description, String category,
                              BigDecimal price, String version) {
    public static ProductResponse from(DigitalProduct product) {
        return new ProductResponse(product.id(), product.name(), product.description(),
                product.category(), product.price(), product.version());
    }
}
