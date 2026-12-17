package com.example.digitalmarketplace.repository;

import com.example.digitalmarketplace.entity.DigitalProduct;
import com.example.digitalmarketplace.entity.ProductFile;
import org.springframework.stereotype.Repository;
import java.util.*;
import java.util.concurrent.ConcurrentSkipListMap;
import java.util.concurrent.atomic.AtomicLong;

@Repository
public class ProductRepository {
    private final Map<Long, DigitalProduct> products = new ConcurrentSkipListMap<>();
    private final Map<Long, ProductFile> files = new ConcurrentSkipListMap<>();
    private final AtomicLong productIds = new AtomicLong();
    private final AtomicLong fileIds = new AtomicLong();

    public DigitalProduct save(DigitalProduct product) {
        Long id = product.id() == null ? productIds.incrementAndGet() : product.id();
        var saved = new DigitalProduct(id, product.name(), product.description(),
                product.category(), product.price(), product.version());
        products.put(id, saved);
        return saved;
    }

    public Optional<DigitalProduct> findById(Long id) {
        return Optional.ofNullable(products.get(id));
    }

    public List<DigitalProduct> findAllByOrderById() {
        return List.copyOf(products.values());
    }

    public void delete(DigitalProduct product) {
        files.values().removeIf(file -> file.productId().equals(product.id()));
        products.remove(product.id());
    }

    public ProductFile saveFile(ProductFile file) {
        var saved = new ProductFile(fileIds.incrementAndGet(), file.productId(),
                file.fileName(), file.fileType(), file.fileUrl());
        files.put(saved.id(), saved);
        return saved;
    }

    public List<ProductFile> findFiles(Long id) {
        return files.values().stream().filter(file -> file.productId().equals(id)).toList();
    }
}
