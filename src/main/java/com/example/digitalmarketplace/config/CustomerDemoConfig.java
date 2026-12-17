package com.example.digitalmarketplace.config;

import com.example.digitalmarketplace.dto.request.CustomerRequest;
import com.example.digitalmarketplace.repository.CustomerRepository;
import com.example.digitalmarketplace.service.PurchaseService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(name = "marketplace.demo", havingValue = "true", matchIfMissing = true)
public class CustomerDemoConfig {
    @Bean
    CommandLineRunner demoCustomer(PurchaseService purchases, CustomerRepository customers) {
        return args -> {
            if (!customers.existsByEmail("demo@example.org")) {
                purchases.createCustomer(new CustomerRequest("Demo Customer", "demo@example.org"));
            }
        };
    }
}
