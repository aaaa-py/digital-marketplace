package com.example.digitalmarketplace;

import com.example.digitalmarketplace.dto.request.CustomerRequest;
import com.example.digitalmarketplace.dto.request.ProductRequest;
import com.example.digitalmarketplace.dto.request.PurchaseRequest;
import com.example.digitalmarketplace.service.CatalogService;
import com.example.digitalmarketplace.service.PurchaseService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

class PublicationTest extends IntegrationTest {
    @Autowired EmbeddedKafkaBroker broker;
    @Autowired CatalogService catalog;
    @Autowired PurchaseService purchases;
    @Autowired JdbcTemplate jdbc;
    @Autowired ObjectMapper json;

    @Test
    void committedPurchaseReachesKafkaAndOutboxIsMarkedPublished() throws Exception {
        var customer = purchases.createCustomer(new CustomerRequest("Alex", UUID.randomUUID() + "@example.org"));
        var product = catalog.create(new ProductRequest("Guide", "Reading Kafka events",
                "Books", new BigDecimal("24.95"), "1.0"));
        var settings = Map.<String, Object>of(
                ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, broker.getBrokersAsString(),
                ConsumerConfig.GROUP_ID_CONFIG, "publication-test-" + UUID.randomUUID(),
                ConsumerConfig.ENABLE_AUTO_COMMIT_CONFIG, false);

        try (var reader = new KafkaConsumer<>(settings, new StringDeserializer(), new StringDeserializer())) {
            // Read only new records from the test broker's single partition.
            var partition = new TopicPartition("product-purchased", 0);
            reader.assign(List.of(partition));
            long offset = reader.endOffsets(List.of(partition), Duration.ofSeconds(15)).get(partition);
            reader.seek(partition, offset);

            var purchase = purchases.buy(new PurchaseRequest(customer.id(), product.id()));
            var event = json.readTree(readPurchase(reader, purchase.id().toString()));
            assertThat(event.required("eventType").asText()).isEqualTo("ProductPurchased");
            assertThat(event.required("purchaseId").asLong()).isEqualTo(purchase.id());
            assertThat(event.required("customerId").asLong()).isEqualTo(customer.id());
            assertThat(event.required("productId").asLong()).isEqualTo(product.id());
            UUID.fromString(event.required("eventId").asText());
            Instant.parse(event.required("timestamp").asText());

            await().atMost(Duration.ofSeconds(15)).untilAsserted(() ->
                    assertThat(jdbc.queryForObject("""
                            SELECT count(*) FROM event_outbox
                            WHERE purchase_id = ? AND event_type = 'ProductPurchased'
                              AND published_at IS NOT NULL
                            """, Long.class, purchase.id())).isOne());
        }
    }

    private String readPurchase(KafkaConsumer<String, String> reader, String key) {
        long deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
        while (System.nanoTime() < deadline) {
            for (var record : reader.poll(Duration.ofMillis(250))) {
                if (key.equals(record.key())) {
                    return record.value();
                }
            }
        }
        throw new AssertionError("No product-purchased record for purchase " + key);
    }
}
