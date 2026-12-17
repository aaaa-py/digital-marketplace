package com.example.digitalmarketplace.service;

import com.example.digitalmarketplace.dto.request.*;
import com.example.digitalmarketplace.dto.response.*;
import com.example.digitalmarketplace.entity.*;
import com.example.digitalmarketplace.exception.ApiException;
import com.example.digitalmarketplace.repository.ProductRepository;
import com.example.digitalmarketplace.repository.PurchaseRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class CatalogService {
    private final ProductRepository products;

    private final PurchaseRepository purchases;

    public CatalogService(ProductRepository products, PurchaseRepository purchases) {
        this.purchases = purchases;
        this.products = products;
    }

    public synchronized DigitalProduct require(Long id) {
        return products.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    public synchronized ProductResponse get(Long id) {
        return ProductResponse.from(require(id));
    }

    public synchronized List<ProductResponse> list() {
        return products.findAllByOrderById().stream().map(ProductResponse::from).toList();
    }

    public synchronized ProductResponse create(ProductRequest request) {
        return save(null, request);
    }

    public synchronized ProductResponse update(Long id, ProductRequest request) {
        require(id);
        return save(id, request);
    }

    private ProductResponse save(Long id, ProductRequest request) {
        var product = new DigitalProduct(id, request.name(), request.description(),
                request.category(), request.price(), request.version());
        return ProductResponse.from(products.save(product));
    }

    public synchronized void delete(Long id) {
        DigitalProduct product = require(id);
        if (purchases.existsByProductId(id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Cannot delete a purchased product");
        }
        products.delete(product);
    }

    public synchronized FileMetadata addFile(Long id, FileRequest request) {
        require(id);
        var file = new ProductFile(null, id, request.fileName(), request.fileType(), request.fileUrl());
        return FileMetadata.from(products.saveFile(file));
    }

    public synchronized List<ProductFile> requireFiles(Long id) {
        require(id);
        return products.findFiles(id);
    }

    public synchronized List<FileMetadata> files(Long id) {
        return requireFiles(id).stream().map(FileMetadata::from).toList();
    }
}
