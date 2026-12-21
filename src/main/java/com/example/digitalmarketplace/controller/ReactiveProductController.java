package com.example.digitalmarketplace.controller;

import com.example.digitalmarketplace.dto.response.ProductResponse;
import com.example.digitalmarketplace.service.ReactiveCatalog;
import jakarta.validation.constraints.Positive;
import org.springframework.http.MediaType;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/reactive/products")
@Validated
public class ReactiveProductController {
    private final ReactiveCatalog catalog;

    public ReactiveProductController(ReactiveCatalog catalog) {
        this.catalog = catalog;
    }

    @GetMapping("/{id}")
    public Mono<ProductResponse> get(@PathVariable @Positive Long id) {
        return catalog.get(id);
    }

    @GetMapping(produces = {MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_NDJSON_VALUE})
    public Flux<ProductResponse> list() {
        return catalog.list();
    }
}
