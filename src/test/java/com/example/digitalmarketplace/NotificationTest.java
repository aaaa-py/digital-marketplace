package com.example.digitalmarketplace;

import com.example.digitalmarketplace.client.NotificationClient;
import com.example.digitalmarketplace.dto.request.*;
import com.example.digitalmarketplace.event.MarketplaceEvent;
import com.example.digitalmarketplace.event.MarketplaceEvent.Type;
import com.example.digitalmarketplace.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.transaction.support.TransactionTemplate;
import reactor.core.publisher.Flux;
import reactor.test.StepVerifier;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import static org.assertj.core.api.Assertions.assertThat;

class NotificationTest extends IntegrationTest {
    @Autowired CatalogService catalog;
    @Autowired PurchaseService purchases;
    @Autowired NotificationService notifications;
    @Autowired TransactionTemplate transaction;
    @Autowired org.springframework.context.ApplicationEventPublisher publisher;

    @Test
    void ignoresOtherCustomersTypesAndRolledBackEvents() {
        var expected = event(19L, Type.AccessGranted);
        StepVerifier.create(notifications.feed(19L, Type.AccessGranted).take(1))
                .then(() -> {
                    transaction.executeWithoutResult(status -> {
                        publisher.publishEvent(event(19L, Type.AccessGranted));
                        status.setRollbackOnly();
                    });
                    notifications.afterCommit(event(18L, Type.AccessGranted));
                    notifications.afterCommit(event(19L, Type.ProductPurchased));
                    notifications.afterCommit(expected);
                })
                .expectNext(expected).expectComplete().verify(Duration.ofSeconds(5));
    }

    @Test
    void webClientReceivesKafkaNotificationsForBothStreams(@LocalServerPort int port) {
        var customer = purchases.createCustomer(new CustomerRequest("Ira", UUID.randomUUID() + "@example.org"));
        var product = catalog.create(new ProductRequest("Clouds", "Sound pack", "Audio", BigDecimal.TEN, "1"));
        var client = new NotificationClient("http://127.0.0.1:" + port);
        var events = Flux.merge(client.subscribe(customer.id(), Type.ProductPurchased).take(1),
                client.subscribe(customer.id(), Type.AccessGranted).take(1));
        StepVerifier.create(events.collectList())
                .then(() -> {
                    org.awaitility.Awaitility.await().atMost(Duration.ofSeconds(10))
                            .until(() -> notifications.subscribers() >= 2);
                    purchases.buy(new PurchaseRequest(customer.id(), product.id()));
                })
                .assertNext(received -> {
                    assertThat(received).extracting(MarketplaceEvent::eventType)
                            .containsExactlyInAnyOrder(Type.ProductPurchased, Type.AccessGranted);
                    assertThat(received).allMatch(event -> event.customerId().equals(customer.id())
                            && event.productId().equals(product.id()));
                    assertThat(received.getFirst().purchaseId()).isEqualTo(received.getLast().purchaseId());
                }).expectComplete().verify(Duration.ofSeconds(40));
    }

    private MarketplaceEvent event(Long customerId, Type type) {
        return new MarketplaceEvent(UUID.randomUUID(), 1L, customerId, 1L, Instant.now(), type);
    }
}
