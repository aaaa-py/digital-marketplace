package com.example.digitalmarketplace.dto.response;

import com.example.digitalmarketplace.entity.ProductAccess;

import java.time.Instant;

public record AccessResponse(Long id, Long purchaseId, Long customerId, Long productId, Instant grantedAt) {
    public static AccessResponse from(ProductAccess access) {
        return new AccessResponse(access.id(), access.purchaseId(), access.customerId(),
                access.productId(), access.grantedAt());
    }
}
