package com.example.digitalmarketplace.repository;

import com.example.digitalmarketplace.entity.Purchase;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class PurchaseRepository {
    private final Map<Long, Purchase> purchases = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public Purchase save(Purchase purchase) {
        Purchase saved = new Purchase(sequence.incrementAndGet(), purchase.customerId(),
                purchase.productId(), purchase.price(), purchase.purchaseDate(), purchase.status());
        purchases.put(saved.id(), saved);
        return saved;
    }

    public Optional<Purchase> findById(Long id) {
        return Optional.ofNullable(purchases.get(id));
    }

    public List<Purchase> findByCustomerIdOrderByIdDesc(Long customerId) {
        return purchases.values().stream()
                .filter(purchase -> purchase.customerId().equals(customerId))
                .sorted(Comparator.comparing(Purchase::id).reversed())
                .toList();
    }

    public boolean existsByCustomerIdAndProductId(Long customerId, Long productId) {
        return purchases.values().stream().anyMatch(purchase ->
                purchase.customerId().equals(customerId) && purchase.productId().equals(productId));
    }

    public boolean existsByProductId(Long productId) {
        return purchases.values().stream().anyMatch(purchase -> purchase.productId().equals(productId));
    }
}
