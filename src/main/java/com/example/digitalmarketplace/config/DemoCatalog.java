package com.example.digitalmarketplace.config;

import com.example.digitalmarketplace.dto.request.*;
import com.example.digitalmarketplace.service.CatalogService;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;
import java.math.BigDecimal;

@Configuration
@ConditionalOnProperty(name = "marketplace.demo", havingValue = "true", matchIfMissing = true)
public class DemoCatalog {
    @Bean
    ApplicationRunner catalogData(CatalogService catalog, com.example.digitalmarketplace.repository.ProductRepository products) {
        return args -> {
            if (products.count() != 0) {
                return;
            }
            var book = catalog.create(new ProductRequest("Java Workshop", "Exercises with solutions",
                    "Books", new BigDecimal("499.00"), "1.0"));
            catalog.addFile(book.id(), new FileRequest("workshop.pdf", "application/pdf",
                    "https://example.org/workshop.pdf"));
            catalog.create(new ProductRequest("Studio", "Landing page template",
                    "Templates", new BigDecimal("950.00"), "2.0"));
        };
    }
}
