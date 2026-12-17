package com.example.digitalmarketplace.service;

import com.example.digitalmarketplace.dto.request.*;
import com.example.digitalmarketplace.dto.response.*;
import com.example.digitalmarketplace.entity.*;
import com.example.digitalmarketplace.exception.ApiException;
import com.example.digitalmarketplace.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.cache.annotation.*;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class CatalogService {
    private final ProductRepository products;
    private final ProductFileRepository productFiles;
    private final PurchaseRepository purchases;

    public CatalogService(ProductRepository products, ProductFileRepository productFiles,
                          PurchaseRepository purchases) {
        this.products = products;
        this.productFiles = productFiles;
        this.purchases = purchases;
    }

    public DigitalProduct require(Long id) {
        return products.findById(id).orElseThrow(this::missing);
    }

    @Transactional
    public DigitalProduct lockProduct(Long id) {
        return products.lockById(id).orElseThrow(this::missing);
    }

    private ApiException missing() {
        return new ApiException(HttpStatus.NOT_FOUND, "Product not found");
    }

    @Cacheable(cacheNames = "product", key = "#id")
    public ProductResponse get(Long id) {
        return ProductResponse.from(require(id));
    }

    @Cacheable(cacheNames = "catalog", key = "'all'")
    public List<ProductResponse> list() {
        return products.findAllByOrderById().stream().map(ProductResponse::from).toList();
    }

    @Transactional
    @CacheEvict(cacheNames = "catalog", key = "'all'")
    public ProductResponse create(ProductRequest request) {
        var product = new DigitalProduct(request.name(), request.description(),
                request.category(), request.price(), request.version());
        return ProductResponse.from(products.save(product));
    }

    @Transactional
    @CachePut(cacheNames = "product", key = "#id")
    @CacheEvict(cacheNames = "catalog", key = "'all'")
    public ProductResponse update(Long id, ProductRequest request) {
        DigitalProduct product = lockProduct(id);
        product.update(request.name(), request.description(), request.category(), request.price(), request.version());
        return ProductResponse.from(product);
    }

    @Transactional
    @Caching(evict = {
            @CacheEvict(cacheNames = {"product", "files"}, key = "#id"),
            @CacheEvict(cacheNames = "catalog", key = "'all'")
    })
    public void delete(Long id) {
        DigitalProduct product = lockProduct(id);
        if (purchases.existsByProductId(id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Cannot delete a purchased product");
        }
        products.delete(product);
    }

    @Transactional
    @CacheEvict(cacheNames = "files", key = "#id")
    public FileMetadata addFile(Long id, FileRequest request) {
        var file = new ProductFile(lockProduct(id), request.fileName(), request.fileType(), request.fileUrl());
        return FileMetadata.from(productFiles.save(file));
    }

    public List<ProductFile> requireFiles(Long id) {
        require(id);
        return productFiles.findByProductIdOrderById(id);
    }

    @Cacheable(cacheNames = "files", key = "#id")
    public List<FileMetadata> files(Long id) {
        return requireFiles(id).stream().map(FileMetadata::from).toList();
    }
}
