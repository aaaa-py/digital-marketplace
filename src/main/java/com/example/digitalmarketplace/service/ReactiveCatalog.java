package com.example.digitalmarketplace.service;

import com.example.digitalmarketplace.dto.response.ProductResponse;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

@Service
public class ReactiveCatalog {
    private final CatalogService catalog;

    public ReactiveCatalog(CatalogService catalog) {
        this.catalog = catalog;
    }

    public Mono<ProductResponse> get(Long id) {
        return Mono.fromCallable(() -> catalog.get(id))
                .subscribeOn(Schedulers.boundedElastic());
    }

    public Flux<ProductResponse> list() {
        return Mono.fromCallable(catalog::list)
                .subscribeOn(Schedulers.boundedElastic())
                .flatMapMany(Flux::fromIterable);
    }
}
