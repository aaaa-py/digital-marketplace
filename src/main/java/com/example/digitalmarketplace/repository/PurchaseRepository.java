package com.example.digitalmarketplace.repository;

import com.example.digitalmarketplace.entity.Purchase;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {
    boolean existsByCustomerIdAndProductId(Long customerId, Long productId);
    List<Purchase> findByCustomerIdOrderByIdDesc(Long customerId);
    boolean existsByProductId(Long productId);
}
