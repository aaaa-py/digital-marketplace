package com.example.digitalmarketplace.controller;

import com.example.digitalmarketplace.dto.request.CustomerRequest;
import com.example.digitalmarketplace.dto.response.AccessResponse;
import com.example.digitalmarketplace.dto.response.CustomerResponse;
import com.example.digitalmarketplace.dto.response.DownloadResponse;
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

import java.util.List;

@RestController
@RequestMapping("/api/customers")
@Validated
public class CustomerController {
    private final PurchaseService purchases;

    public CustomerController(PurchaseService purchases) {
        this.purchases = purchases;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public CustomerResponse create(@Valid @RequestBody CustomerRequest request) {
        return purchases.createCustomer(request);
    }

    @GetMapping("/{id}")
    public CustomerResponse get(@PathVariable @Positive Long id) {
        return purchases.customer(id);
    }

    @GetMapping("/{id}/purchases")
    public List<PurchaseResponse> history(@PathVariable @Positive Long id) {
        return purchases.history(id);
    }

    @GetMapping("/{id}/access")
    public List<AccessResponse> access(@PathVariable @Positive Long id) {
        return purchases.access(id);
    }

    @GetMapping("/{customerId}/access/{productId}/files")
    public List<DownloadResponse> downloads(@PathVariable @Positive Long customerId,
                                            @PathVariable @Positive Long productId) {
        return purchases.downloads(customerId, productId);
    }
}
