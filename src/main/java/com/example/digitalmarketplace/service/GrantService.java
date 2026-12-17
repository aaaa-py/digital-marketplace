package com.example.digitalmarketplace.service;

import com.example.digitalmarketplace.entity.*;
import com.example.digitalmarketplace.event.EventOutbox;
import com.example.digitalmarketplace.event.MarketplaceEvent;
import com.example.digitalmarketplace.repository.ProductAccessRepository;
import com.example.digitalmarketplace.repository.PurchaseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class GrantService {
    private static final Logger log = LoggerFactory.getLogger(GrantService.class);
    private final PurchaseRepository purchases;
    private final ProductAccessRepository accesses;
    private final EventOutbox outbox;
    private final JdbcTemplate jdbc;
    private final ApplicationEventPublisher notifications;

    public GrantService(PurchaseRepository purchases, ProductAccessRepository accesses,
                        EventOutbox outbox, JdbcTemplate jdbc, ApplicationEventPublisher notifications) {
        this.notifications = notifications;
        this.purchases = purchases;
        this.accesses = accesses;
        this.outbox = outbox;
        this.jdbc = jdbc;
    }

    @Transactional
    @CacheEvict(cacheNames = "access", key = "#event.customerId()")
    public void grant(MarketplaceEvent event) {
        Purchase purchase = purchases.lockById(event.purchaseId()).orElseThrow();
        if (purchase.status() != PurchaseStatus.COMPLETED
                || !purchase.customerId().equals(event.customerId())
                || !purchase.productId().equals(event.productId())) {
            throw new IllegalArgumentException("Purchase does not match event");
        }
        if (accesses.existsByPurchaseId(purchase.id())) {
            log.info("Skipped repeated purchase event {}", event.eventId());
            return;
        }
        accesses.save(new ProductAccess(purchase));
        outbox.enqueue(purchase, MarketplaceEvent.Type.AccessGranted);
        notifications.publishEvent(event);
        log.info("Processed purchase event {}", event.eventId());
    }

    @Transactional
    public void recordSale(MarketplaceEvent event) {
        int inserted = jdbc.update("""
                INSERT INTO catalog_grants (purchase_id, product_id, event_id)
                VALUES (?, ?, ?) ON CONFLICT DO NOTHING
                """, event.purchaseId(), event.productId(), event.eventId());
        if (inserted == 1) {
            notifications.publishEvent(event);
        }
        log.info("Processed access event {}, new sales: {}", event.eventId(), inserted);
    }
}
