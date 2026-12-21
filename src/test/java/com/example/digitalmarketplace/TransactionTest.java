package com.example.digitalmarketplace;

import com.example.digitalmarketplace.dto.request.CustomerRequest;
import com.example.digitalmarketplace.dto.request.ProductRequest;
import com.example.digitalmarketplace.dto.request.PurchaseRequest;
import com.example.digitalmarketplace.service.CatalogService;
import com.example.digitalmarketplace.service.PurchaseService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransactionTest extends IntegrationTest {
    @Autowired JdbcTemplate jdbc;
    @Autowired CatalogService catalog;
    @Autowired PurchaseService purchases;

    @Test
    void failedAccessGrantRollsBackPurchase() {
        PurchaseRequest request = newOrder();
        // Only this customer's grant fails. The purchase insert must roll back with it.
        jdbc.execute("""
                ALTER TABLE product_accesses ADD CONSTRAINT reject_test_grant
                CHECK (customer_id <> %d) NOT VALID
                """.formatted(request.customerId()));
        try {
            assertThatThrownBy(() -> purchases.buy(request))
                    .isInstanceOf(DataIntegrityViolationException.class)
                    .hasStackTraceContaining("reject_test_grant");
            assertThat(purchaseCount(request)).isZero();
            assertThat(jdbc.queryForObject(
                    "SELECT count(*) FROM product_accesses WHERE customer_id = ? AND product_id = ?",
                    Long.class, request.customerId(), request.productId())).isZero();
        } finally {
            jdbc.execute("ALTER TABLE product_accesses DROP CONSTRAINT reject_test_grant");
        }
        purchases.buy(request);
        assertThat(purchaseCount(request)).isOne();
    }

    @Test
    void postgresRejectsDuplicatePurchaseEvenWhenBypassingService() {
        PurchaseRequest request = newOrder();
        Long purchaseId = purchases.buy(request).id();
        assertThatThrownBy(() -> jdbc.update("""
                INSERT INTO purchases (customer_id, product_id, price, purchase_date, status)
                SELECT customer_id, product_id, price, purchase_date, status
                FROM purchases WHERE id = ?
                """, purchaseId)).isInstanceOf(DuplicateKeyException.class);
        assertThat(purchaseCount(request)).isOne();
    }

    private long purchaseCount(PurchaseRequest request) {
        return jdbc.queryForObject(
                "SELECT count(*) FROM purchases WHERE customer_id = ? AND product_id = ?",
                Long.class, request.customerId(), request.productId());
    }

    private PurchaseRequest newOrder() {
        var customer = purchases.createCustomer(new CustomerRequest("Alex", UUID.randomUUID() + "@example.org"));
        var product = catalog.create(new ProductRequest("Patterns", "Vector patterns",
                "Graphics", new BigDecimal("4.99"), "1.0"));
        return new PurchaseRequest(customer.id(), product.id());
    }
}
