package com.example.digitalmarketplace.repository;

import com.example.digitalmarketplace.entity.Purchase;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

public interface PurchaseRepository extends JpaRepository<Purchase, Long> {
    boolean existsByCustomerIdAndProductId(Long customerId, Long productId);
    List<Purchase> findByCustomerIdOrderByIdDesc(Long customerId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Purchase p where p.id = :id")
    Optional<Purchase> lockById(Long id);

    boolean existsByProductId(Long productId);
}
