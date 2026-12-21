package com.example.digitalmarketplace;

import com.example.digitalmarketplace.dto.request.*;
import com.example.digitalmarketplace.dto.response.AccessResponse;
import com.example.digitalmarketplace.exception.ApiException;
import com.example.digitalmarketplace.service.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import static org.assertj.core.api.Assertions.*;

class AccessCacheTest extends IntegrationTest {
    @Autowired CatalogService catalog;
    @Autowired PurchaseService purchases;
    @Autowired CacheManager caches;
    @Autowired StringRedisTemplate redis;

    @Test
    void accessListExpiresAndIsEvictedOnGrant() {
        var order = order();
        long customer = order.customerId();
        String key = SCHEMA + ":access::" + customer;
        assertThat(purchases.access(customer)).isEmpty();
        assertThat(redis.getExpire(key)).isPositive();
        var receipt = purchases.buy(order);
        org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(30))
                .until(() -> !Boolean.TRUE.equals(redis.hasKey(key)));
        assertThat(purchases.access(customer)).extracting(AccessResponse::purchaseId).containsExactly(receipt.id());
        assertThat(purchases.access(customer)).extracting(AccessResponse::productId).containsExactly(order.productId());
    }

    @Test
    void cachedGrantCannotAuthorizeDownload() {
        var order = order();
        var stale = new AccessResponse(1L, 1L, order.customerId(), order.productId(), Instant.EPOCH);
        caches.getCache("access").put(order.customerId(), List.of(stale));
        assertThat(purchases.access(order.customerId())).containsExactly(stale);
        assertThatThrownBy(() -> purchases.downloads(order.customerId(), order.productId()))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.status()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    private PurchaseRequest order() {
        var customer = purchases.createCustomer(new CustomerRequest("Mira", UUID.randomUUID() + "@example.org"));
        var product = catalog.create(new ProductRequest("EP", "Tracks", "Music", BigDecimal.TEN, "1"));
        return new PurchaseRequest(customer.id(), product.id());
    }
}
