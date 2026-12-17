package com.example.digitalmarketplace.dto.request;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record PurchaseRequest(@NotNull @Positive Long customerId, @NotNull @Positive Long productId) {}
