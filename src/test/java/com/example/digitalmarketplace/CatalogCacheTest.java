package com.example.digitalmarketplace;

import com.example.digitalmarketplace.dto.request.FileRequest;
import com.example.digitalmarketplace.dto.request.ProductRequest;
import com.example.digitalmarketplace.dto.response.ProductResponse;
import com.example.digitalmarketplace.service.CatalogService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

class CatalogCacheTest extends IntegrationTest {
    @Autowired CatalogService catalog;
    @Autowired CacheManager caches;
    @Autowired StringRedisTemplate redis;
    @Autowired JdbcTemplate jdbc;
    @Autowired TransactionTemplate transactions;

    @Test
    void readsPopulateExpiringKeysAndUseCachedProduct() {
        Long id = catalog.create(product("12.50")).id();
        caches.getCache("product").evict(id);
        assertThat(catalog.get(id).price()).isEqualByComparingTo("12.50");
        assertThat(catalog.list()).extracting(ProductResponse::id).contains(id);
        assertThat(redis.getExpire(SCHEMA + ":product::" + id)).isPositive();
        assertThat(redis.getExpire(SCHEMA + ":catalog::all")).isPositive();

        // Bypass the service to distinguish a cache hit from a second SQL read.
        jdbc.update("UPDATE digital_products SET price = 99.99 WHERE id = ?", id);
        assertThat(catalog.get(id).price()).isEqualByComparingTo("12.50");
        caches.getCache("product").evict(id);
        assertThat(catalog.get(id).price()).isEqualByComparingTo("99.99");
        caches.getCache("catalog").evict("all");
    }

    @Test
    void writesRefreshTheProductAndInvalidateListsAfterCommit() {
        catalog.list();
        Long id = catalog.create(product("12.50")).id();
        assertThat(redis.hasKey(SCHEMA + ":catalog::all")).isFalse();
        catalog.list();
        catalog.get(id);

        catalog.update(id, product("15.99"));
        assertThat(redis.hasKey(SCHEMA + ":catalog::all")).isFalse();
        var updated = caches.getCache("product").get(id, ProductResponse.class);
        assertThat(updated).isNotNull();
        assertThat(updated.price()).isEqualByComparingTo("15.99");

        var first = catalog.addFile(id, new FileRequest("first.pdf", "application/pdf", "https://example.org/first.pdf"));
        assertThat(catalog.files(id)).containsExactly(first);
        String files = SCHEMA + ":files::" + id;
        assertThat(redis.getExpire(files)).isPositive();
        assertThat(redis.opsForValue().get(files)).doesNotContain("https://example.org");

        var second = catalog.addFile(id, new FileRequest("second.pdf", "application/pdf", "https://example.org/second.pdf"));
        assertThat(redis.hasKey(files)).isFalse();
        var metadata = catalog.files(id);
        assertThat(metadata).containsExactly(first, second);
        assertThat(catalog.files(id)).containsExactlyElementsOf(metadata);
        catalog.list();
        catalog.get(id);
        catalog.delete(id);
        assertThat(redis.hasKey(SCHEMA + ":product::" + id)).isFalse();
        assertThat(redis.hasKey(SCHEMA + ":catalog::all")).isFalse();
        assertThat(redis.hasKey(files)).isFalse();
    }

    @Test
    void rollbackKeepsPreviouslyCommittedValuesInRedis() {
        Long id = catalog.create(product("12.50")).id();
        catalog.get(id);
        catalog.list();
        transactions.executeWithoutResult(status -> {
            catalog.update(id, product("22.00"));
            status.setRollbackOnly();
        });

        assertThat(redis.hasKey(SCHEMA + ":catalog::all")).isTrue();
        var cached = caches.getCache("product").get(id, ProductResponse.class);
        assertThat(cached).isNotNull();
        assertThat(cached.price()).isEqualByComparingTo("12.50");
        assertThat(jdbc.queryForObject("SELECT price FROM digital_products WHERE id = ?", BigDecimal.class, id))
                .isEqualByComparingTo("12.50");
    }

    private ProductRequest product(String price) {
        return new ProductRequest("Guide", "Working with caches", "Books", new BigDecimal(price), "1.0");
    }
}
