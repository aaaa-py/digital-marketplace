package com.example.digitalmarketplace.entity;

import java.math.BigDecimal;
import java.time.Instant;

public record Purchase(Long id, Long customerId, Long productId, BigDecimal price,
                       Instant purchaseDate, PurchaseStatus status) {}
