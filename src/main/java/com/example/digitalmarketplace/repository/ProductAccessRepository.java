package com.example.digitalmarketplace.repository;

import com.example.digitalmarketplace.entity.ProductAccess;
import org.springframework.stereotype.Repository;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class ProductAccessRepository {
    private final Map<Long, ProductAccess> accesses = new ConcurrentHashMap<>();
    private final AtomicLong sequence = new AtomicLong();

    public ProductAccess save(ProductAccess access) {
        ProductAccess saved = new ProductAccess(sequence.incrementAndGet(), access.purchaseId(),
                access.customerId(), access.productId(), access.grantedAt());
        accesses.put(saved.id(), saved);
        return saved;
    }

    public List<ProductAccess> findByCustomerIdOrderByIdDesc(Long customerId) {
        return accesses.values().stream()
                .filter(access -> access.customerId().equals(customerId))
                .sorted(Comparator.comparing(ProductAccess::id).reversed())
                .toList();
    }

    public boolean existsByCustomerIdAndProductId(Long customerId, Long productId) {
        return accesses.values().stream().anyMatch(access ->
                access.customerId().equals(customerId) && access.productId().equals(productId));
    }
}
