package com.example.digitalmarketplace.controller;

import com.example.digitalmarketplace.dto.request.*;
import com.example.digitalmarketplace.dto.response.*;
import com.example.digitalmarketplace.service.CatalogService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/products")
@Validated
public class ProductController {
    private final CatalogService catalog;

    public ProductController(CatalogService catalog) {
        this.catalog = catalog;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProductResponse create(@Valid @RequestBody ProductRequest request) {
        return catalog.create(request);
    }

    @GetMapping
    public List<ProductResponse> list() {
        return catalog.list();
    }

    @GetMapping("/{id}")
    public ProductResponse get(@PathVariable @Positive Long id) {
        return catalog.get(id);
    }

    @PutMapping("/{id}")
    public ProductResponse update(@PathVariable @Positive Long id, @Valid @RequestBody ProductRequest request) {
        return catalog.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable @Positive Long id) {
        catalog.delete(id);
    }

    @PostMapping("/{id}/files")
    @ResponseStatus(HttpStatus.CREATED)
    public FileMetadata addFile(@PathVariable @Positive Long id, @Valid @RequestBody FileRequest request) {
        return catalog.addFile(id, request);
    }

    @GetMapping("/{id}/files")
    public List<FileMetadata> files(@PathVariable @Positive Long id) {
        return catalog.files(id);
    }
}
