package com.example.digitalmarketplace.event;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import java.util.concurrent.TimeUnit;

@Component
public class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private final EventOutbox outbox;
    private final KafkaTemplate<String, String> kafka;
    private final ObjectMapper json;

    public OutboxPublisher(EventOutbox outbox, KafkaTemplate<String, String> kafka, ObjectMapper json) {
        this.outbox = outbox;
        this.kafka = kafka;
        this.json = json;
    }

    @Scheduled(fixedDelayString = "${marketplace.publish-delay-ms}")
    public void publish() {
        for (MarketplaceEvent event : outbox.pending()) {
            try {
                kafka.send(event.eventType().topic(), event.purchaseId().toString(), json.writeValueAsString(event))
                        .get(20, TimeUnit.SECONDS);
                outbox.acknowledge(event.eventId());
                log.info("Published {} event={} purchase={}", event.eventType(), event.eventId(), event.purchaseId());
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception ex) {
                log.warn("Will retry event {}", event.eventId(), ex);
                outbox.retryLater(event.eventId());
                return;
            }
        }
    }
}
