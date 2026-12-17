package com.example.digitalmarketplace.repository;

import com.example.digitalmarketplace.entity.ProductAccess;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductAccessRepository extends JpaRepository<ProductAccess, Long> {
    boolean existsByPurchaseId(Long purchaseId);
    boolean existsByCustomerIdAndProductId(Long customerId, Long productId);
    List<ProductAccess> findByCustomerIdOrderByIdDesc(Long customerId);
}
