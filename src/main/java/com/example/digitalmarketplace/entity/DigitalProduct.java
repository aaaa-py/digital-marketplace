package com.example.digitalmarketplace.entity;

import java.math.BigDecimal;

public record DigitalProduct(Long id, String name, String description, String category,
                             BigDecimal price, String version) {}
