package com.example.digitalmarketplace.repository;

import com.example.digitalmarketplace.entity.ProductFile;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductFileRepository extends JpaRepository<ProductFile, Long> {
    List<ProductFile> findByProductIdOrderById(Long productId);
}
