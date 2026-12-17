package com.example.digitalmarketplace.repository;

import com.example.digitalmarketplace.entity.DigitalProduct;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<DigitalProduct, Long> {
    List<DigitalProduct> findAllByOrderById();

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from DigitalProduct p where p.id = :id")
    Optional<DigitalProduct> lockById(Long id);
}
