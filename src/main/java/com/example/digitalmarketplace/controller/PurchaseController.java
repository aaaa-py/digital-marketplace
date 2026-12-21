package com.example.digitalmarketplace.controller;

import com.example.digitalmarketplace.dto.request.PurchaseRequest;
import com.example.digitalmarketplace.dto.response.PurchaseResponse;
import com.example.digitalmarketplace.service.PurchaseService;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Positive;
import org.springframework.http.HttpStatus;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/purchases")
@Validated
public class PurchaseController {
    private final PurchaseService purchases;

    public PurchaseController(PurchaseService purchases) {
        this.purchases = purchases;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PurchaseResponse buy(@Valid @RequestBody PurchaseRequest request) {
        return purchases.buy(request);
    }

    @GetMapping("/{id}")
    public PurchaseResponse get(@PathVariable @Positive Long id) {
        return purchases.purchase(id);
    }
}
