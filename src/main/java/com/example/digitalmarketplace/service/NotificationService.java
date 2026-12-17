package com.example.digitalmarketplace.service;

import com.example.digitalmarketplace.event.MarketplaceEvent;
import com.example.digitalmarketplace.event.MarketplaceEvent.Type;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.event.TransactionalEventListener;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Sinks;

@Service
public class NotificationService {
    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);
    private final Sinks.Many<MarketplaceEvent> events = Sinks.many().multicast().directBestEffort();

    // Both Kafka listeners may commit concurrently. Serialize writes to the live stream.
    @TransactionalEventListener
    public synchronized void afterCommit(MarketplaceEvent event) {
        var result = events.tryEmitNext(event);
        if (result.isFailure() && result != Sinks.EmitResult.FAIL_ZERO_SUBSCRIBER) {
            log.warn("Live notification {} skipped: {}", event.eventId(), result);
        }
    }

    public int subscribers() {
        return events.currentSubscriberCount();
    }

    public Flux<MarketplaceEvent> feed(Long customerId, Type type) {
        return events.asFlux()
                .filter(event -> event.customerId().equals(customerId))
                .filter(event -> event.eventType() == type);
    }
}
