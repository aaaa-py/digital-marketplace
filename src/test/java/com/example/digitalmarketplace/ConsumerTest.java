package com.example.digitalmarketplace;

import com.example.digitalmarketplace.dto.request.CustomerRequest;
import com.example.digitalmarketplace.dto.request.ProductRequest;
import com.example.digitalmarketplace.dto.request.PurchaseRequest;
import com.example.digitalmarketplace.event.MarketplaceEvent;
import com.example.digitalmarketplace.event.MarketplaceEvent.Type;
import com.example.digitalmarketplace.service.CatalogService;
import com.example.digitalmarketplace.service.PurchaseService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.admin.Admin;
import org.apache.kafka.clients.admin.AdminClientConfig;
import org.apache.kafka.common.TopicPartition;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;

import java.math.BigDecimal;
import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

class ConsumerTest extends IntegrationTest {
    @Autowired CatalogService catalog;
    @Autowired PurchaseService purchases;
    @Autowired JdbcTemplate jdbc;
    @Autowired EmbeddedKafkaBroker broker;
    @Autowired KafkaTemplate<String, String> kafka;
    @Autowired ObjectMapper json;

    @Test
    void redeliveryOfBothEventsDoesNotDuplicateAccessOrStatistics() throws Exception {
        var customer = purchases.createCustomer(new CustomerRequest("Alex", UUID.randomUUID() + "@example.org"));
        var product = catalog.create(new ProductRequest("Guide", "Kafka consumers",
                "Books", new BigDecimal("14.95"), "1.0"));
        Long id = purchases.buy(new PurchaseRequest(customer.id(), product.id())).id();
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() -> assertSingleGrant(id));

        var events = jdbc.query("SELECT * FROM event_outbox WHERE purchase_id = ?", (row, index) ->
                new MarketplaceEvent(row.getObject("event_id", UUID.class), id, row.getLong("customer_id"),
                        row.getLong("product_id"), row.getTimestamp("created_at").toInstant(),
                        Type.valueOf(row.getString("event_type"))), id);
        assertThat(events).extracting(MarketplaceEvent::eventType)
                .containsExactlyInAnyOrder(Type.ProductPurchased, Type.AccessGranted);
        try (Admin admin = Admin.create(Map.of(AdminClientConfig.BOOTSTRAP_SERVERS_CONFIG, broker.getBrokersAsString()))) {
            for (var event : events) {
                replayAndWaitForCommit(admin, event);
            }
        }
        assertSingleGrant(id);
    }

    private void replayAndWaitForCommit(Admin admin, MarketplaceEvent event) throws Exception {
        String group = event.eventType() == Type.ProductPurchased ? "marketplace-access" : "marketplace-catalog";
        var sent = kafka.send(event.eventType().topic(), event.purchaseId().toString(), json.writeValueAsString(event))
                .get(15, TimeUnit.SECONDS).getRecordMetadata();
        var partition = new TopicPartition(sent.topic(), sent.partition());
        // A committed offset identifies the next record, not the one just consumed.
        await().atMost(Duration.ofSeconds(30)).until(() -> {
            var committed = admin.listConsumerGroupOffsets(group).partitionsToOffsetAndMetadata()
                    .get(5, TimeUnit.SECONDS).get(partition);
            return committed != null && committed.offset() > sent.offset();
        });
    }

    private void assertSingleGrant(Long id) {
        assertThat(jdbc.queryForObject("SELECT count(*) FROM product_accesses WHERE purchase_id = ?", Long.class, id)).isOne();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM catalog_grants WHERE purchase_id = ?", Long.class, id)).isOne();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM event_outbox WHERE purchase_id = ?", Long.class, id)).isEqualTo(2L);
        assertThat(jdbc.queryForObject("""
                SELECT count(*) FROM event_outbox WHERE purchase_id = ?
                AND event_type = 'AccessGranted' AND published_at IS NOT NULL
                """, Long.class, id)).isOne();
    }
}
