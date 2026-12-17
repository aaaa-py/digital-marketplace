package com.example.digitalmarketplace.entity;

import java.time.Instant;

public record ProductAccess(Long id, Long purchaseId, Long customerId, Long productId, Instant grantedAt) {}
