package com.example.digitalmarketplace.event;

import java.time.Instant;
import java.util.UUID;

public record MarketplaceEvent(UUID eventId, Long purchaseId, Long customerId, Long productId,
                               Instant timestamp, Type eventType) {
    public enum Type {
        ProductPurchased("product-purchased"),
        AccessGranted("access-granted");

        private final String topic;

        Type(String topic) {
            this.topic = topic;
        }

        public String topic() {
            return topic;
        }
    }
}
