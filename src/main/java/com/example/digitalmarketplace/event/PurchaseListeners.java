package com.example.digitalmarketplace.event;

import com.example.digitalmarketplace.event.MarketplaceEvent.Type;
import com.example.digitalmarketplace.service.GrantService;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class PurchaseListeners {
    private final ObjectMapper json;
    private final EventOutbox outbox;
    private final GrantService grants;

    public PurchaseListeners(ObjectMapper json, EventOutbox outbox, GrantService grants) {
        this.json = json;
        this.outbox = outbox;
        this.grants = grants;
    }

    @KafkaListener(topics = "product-purchased", groupId = "marketplace-access")
    public void purchased(String message) throws JsonProcessingException {
        grants.grant(decode(message, Type.ProductPurchased));
    }

    @KafkaListener(topics = "access-granted", groupId = "marketplace-catalog")
    public void granted(String message) throws JsonProcessingException {
        grants.recordSale(decode(message, Type.AccessGranted));
    }

    private MarketplaceEvent decode(String message, Type type) throws JsonProcessingException {
        MarketplaceEvent event = json.readValue(message, MarketplaceEvent.class);
        if (event == null || event.eventType() != type || !outbox.matches(event)) {
            throw new IllegalArgumentException("Unexpected or unrecognized event");
        }
        return event;
    }
}
