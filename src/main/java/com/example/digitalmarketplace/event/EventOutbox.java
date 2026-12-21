package com.example.digitalmarketplace.event;

import com.example.digitalmarketplace.entity.Purchase;
import com.example.digitalmarketplace.event.MarketplaceEvent.Type;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.UUID;

@Repository
public class EventOutbox {
    private final JdbcTemplate jdbc;

    public EventOutbox(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void enqueue(Purchase purchase, Type type) {
        jdbc.update("""
                INSERT INTO event_outbox
                    (event_id, purchase_id, customer_id, product_id, created_at, event_type)
                VALUES (?, ?, ?, ?, clock_timestamp(), ?)
                """, UUID.randomUUID(), purchase.id(), purchase.customerId(), purchase.productId(), type.name());
    }

    public List<MarketplaceEvent> pending() {
        return jdbc.query("""
                SELECT * FROM event_outbox
                WHERE published_at IS NULL AND next_attempt_at <= now()
                ORDER BY next_attempt_at LIMIT 25
                """, (row, index) -> new MarketplaceEvent(row.getObject("event_id", UUID.class),
                row.getLong("purchase_id"), row.getLong("customer_id"), row.getLong("product_id"),
                row.getTimestamp("created_at").toInstant(), Type.valueOf(row.getString("event_type"))));
    }

    public boolean matches(MarketplaceEvent event) {
        return Boolean.TRUE.equals(jdbc.queryForObject("""
                SELECT EXISTS (SELECT 1 FROM event_outbox
                  WHERE event_id = ? AND purchase_id = ? AND customer_id = ?
                  AND product_id = ? AND event_type = ? AND created_at = ?)
                """, Boolean.class, event.eventId(), event.purchaseId(), event.customerId(), event.productId(),
                event.eventType().name(), java.sql.Timestamp.from(event.timestamp())));
    }

    public void acknowledge(UUID id) {
        jdbc.update("UPDATE event_outbox SET published_at = now() WHERE event_id = ?", id);
    }

    public void retryLater(UUID id) {
        jdbc.update("UPDATE event_outbox SET next_attempt_at = now() + interval '5 seconds' WHERE event_id = ?", id);
    }
}
