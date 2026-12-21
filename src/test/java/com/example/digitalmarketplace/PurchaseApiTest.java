package com.example.digitalmarketplace;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class PurchaseApiTest extends IntegrationTest {
    private static final String DOWNLOADS = "/api/customers/{customerId}/access/{productId}/files";
    private static final String FILE_URL = "https://example.org/manual.pdf";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void purchaseLocksInCatalogPriceAndGrantsOnlyTheBuyerAccess() throws Exception {
        long customer = newCustomer();
        long other = newCustomer();
        long product = newProduct();
        create("/api/products/" + product + "/files",
                Map.of("fileName", "manual.pdf", "fileType", "application/pdf", "fileUrl", FILE_URL));
        mvc.perform(get("/api/products/{id}/files", product))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].fileUrl").doesNotExist());
        mvc.perform(get(DOWNLOADS, customer, product)).andExpect(status().isForbidden());

        send("/api/purchases", Map.of("customerId", customer, "productId", product, "price", 1))
                .andExpect(status().isBadRequest());
        JsonNode receipt = create("/api/purchases", Map.of("customerId", customer, "productId", product));
        long purchase = receipt.get("id").asLong();
        assertThat(receipt.get("status").asText()).isEqualTo("COMPLETED");
        assertThat(receipt.get("price").decimalValue()).isEqualByComparingTo("19.99");

        mvc.perform(put("/api/products/{id}", product).contentType(APPLICATION_JSON)
                        .content(json.writeValueAsBytes(productBody("49.99"))))
                .andExpect(status().isOk());
        mvc.perform(get("/api/purchases/{id}", purchase)).andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value(19.99));
        mvc.perform(get("/api/customers/{id}/purchases", customer)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value((int) purchase));
        org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(30)).untilAsserted(() ->
                mvc.perform(get("/api/customers/{id}/access", customer))
                        .andExpect(jsonPath("$.length()").value(1)));
        mvc.perform(get("/api/customers/{id}/access", customer)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].purchaseId").value((int) purchase));
        mvc.perform(get(DOWNLOADS, customer, product)).andExpect(status().isOk())
                .andExpect(jsonPath("$[0].fileUrl").value(FILE_URL));
        mvc.perform(get(DOWNLOADS, other, product)).andExpect(status().isForbidden());
        mvc.perform(delete("/api/products/{id}", product)).andExpect(status().isConflict());
    }

    @Test
    void customerEmailMustBeValidAndUniqueIgnoringCase() throws Exception {
        send("/api/customers", Map.of("name", "Alex", "email", "invalid"))
                .andExpect(status().isBadRequest());
        send("/api/customers", Map.of("name", " ", "email", "alex@example.org"))
                .andExpect(status().isBadRequest());
        String email = UUID.randomUUID() + "@example.org";
        long customer = create("/api/customers", Map.of("name", "Alex", "email", email)).get("id").asLong();
        mvc.perform(get("/api/customers/{id}", customer)).andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value(email));
        send("/api/customers", Map.of("name", "Sam", "email", email.toUpperCase(java.util.Locale.ROOT)))
                .andExpect(status().isConflict());
    }

    @Test
    void invalidOrMissingReferencesNeverCreatePurchases() throws Exception {
        long customer = newCustomer();
        long product = newProduct();
        send("/api/purchases", Map.of("customerId", customer)).andExpect(status().isBadRequest());
        send("/api/purchases", Map.of("customerId", 0, "productId", product)).andExpect(status().isBadRequest());
        send("/api/purchases", Map.of("customerId", customer, "productId", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
        send("/api/purchases", Map.of("customerId", Long.MAX_VALUE, "productId", product))
                .andExpect(status().isNotFound());
        mvc.perform(get("/api/purchases/{id}", Long.MAX_VALUE)).andExpect(status().isNotFound());
        mvc.perform(get("/api/customers/0")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/customers/{id}/purchases", customer))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
        mvc.perform(delete("/api/products/{id}", product)).andExpect(status().isNoContent());
    }

    @Test
    void parallelRequestsCreateOnlyOnePurchaseAndOneGrant() throws Exception {
        long customer = newCustomer();
        long product = newProduct();
        Map<String, Long> body = Map.of("customerId", customer, "productId", product);
        CyclicBarrier start = new CyclicBarrier(4);
        List<Future<Integer>> futures = new ArrayList<>();
        List<Integer> statuses = new ArrayList<>();
        try (var workers = Executors.newFixedThreadPool(4)) {
            for (int i = 0; i < 4; i++) {
                futures.add(workers.submit(() -> {
                    start.await(10, TimeUnit.SECONDS);
                    return send("/api/purchases", body).andReturn().getResponse().getStatus();
                }));
            }
            for (Future<Integer> future : futures) {
                statuses.add(future.get(15, TimeUnit.SECONDS));
            }
        }
        assertThat(statuses).containsExactlyInAnyOrder(201, 409, 409, 409);
        mvc.perform(get("/api/customers/{id}/purchases", customer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
        org.awaitility.Awaitility.await().atMost(java.time.Duration.ofSeconds(30)).untilAsserted(() ->
                mvc.perform(get("/api/customers/{id}/access", customer))
                        .andExpect(jsonPath("$.length()").value(1)));
        mvc.perform(get("/api/customers/{id}/access", customer))
                .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(1));
    }

    private long newCustomer() throws Exception {
        return create("/api/customers", Map.of("name", "Alex", "email", UUID.randomUUID() + "@example.org"))
                .get("id").asLong();
    }

    private long newProduct() throws Exception {
        return create("/api/products", productBody("19.99")).get("id").asLong();
    }

    private Map<String, Object> productBody(String price) {
        return Map.of("name", "Handbook", "description", "User manual",
                "category", "Books", "version", "1.0", "price", new BigDecimal(price));
    }

    private JsonNode create(String path, Object body) throws Exception {
        return json.readTree(send(path, body).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsByteArray());
    }

    private ResultActions send(String path, Object body) throws Exception {
        return mvc.perform(post(path).contentType(APPLICATION_JSON).content(json.writeValueAsBytes(body)));
    }
}
