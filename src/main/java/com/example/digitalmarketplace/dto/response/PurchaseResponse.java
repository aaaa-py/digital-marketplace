package com.example.digitalmarketplace.dto.response;

import com.example.digitalmarketplace.entity.Purchase;
import com.example.digitalmarketplace.entity.PurchaseStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record PurchaseResponse(Long id, Long customerId, Long productId, BigDecimal price,
                               Instant purchaseDate, PurchaseStatus status) {
    public static PurchaseResponse from(Purchase purchase) {
        return new PurchaseResponse(purchase.id(), purchase.customerId(), purchase.productId(),
                purchase.price(), purchase.purchaseDate(), purchase.status());
    }
}
