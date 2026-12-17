package com.example.digitalmarketplace.service;

import com.example.digitalmarketplace.dto.request.*;
import com.example.digitalmarketplace.dto.response.*;
import com.example.digitalmarketplace.entity.*;
import com.example.digitalmarketplace.event.EventOutbox;
import com.example.digitalmarketplace.event.MarketplaceEvent.Type;
import com.example.digitalmarketplace.exception.ApiException;
import com.example.digitalmarketplace.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;
import java.util.Locale;

@Service
@Transactional(readOnly = true)
public class PurchaseService {
    private final EventOutbox outbox;
    private final CatalogService catalog;
    private final CustomerRepository customers;
    private final PurchaseRepository purchases;
    private final ProductAccessRepository accesses;

    public PurchaseService(CatalogService catalog, CustomerRepository customers,
                           PurchaseRepository purchases, ProductAccessRepository accesses,
                           EventOutbox outbox) {
        this.outbox = outbox;
        this.catalog = catalog;
        this.customers = customers;
        this.purchases = purchases;
        this.accesses = accesses;
    }

    @Transactional
    public CustomerResponse createCustomer(CustomerRequest request) {
        String email = request.email().toLowerCase(Locale.ROOT);
        if (customers.existsByEmail(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
        }
        return CustomerResponse.from(customers.save(new Customer(request.name().strip(), email)));
    }

    public CustomerResponse customer(Long id) {
        return CustomerResponse.from(requireCustomer(id));
    }

    @Transactional
    @CacheEvict(cacheNames = "access", key = "#request.customerId()")
    public PurchaseResponse buy(PurchaseRequest request) {
        Customer customer = requireCustomer(request.customerId());
        DigitalProduct product = catalog.lockProduct(request.productId());
        if (purchases.existsByCustomerIdAndProductId(customer.id(), product.id())) {
            throw new ApiException(HttpStatus.CONFLICT, "Product already purchased");
        }
        Purchase purchase = purchases.save(new Purchase(customer, product));
        accesses.save(new ProductAccess(purchase));
        outbox.enqueue(purchase, Type.ProductPurchased);
        return PurchaseResponse.from(purchase);
    }

    public PurchaseResponse purchase(Long id) {
        return purchases.findById(id).map(PurchaseResponse::from)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Purchase not found"));
    }

    public List<PurchaseResponse> history(Long customerId) {
        requireCustomer(customerId);
        return purchases.findByCustomerIdOrderByIdDesc(customerId).stream()
                .map(PurchaseResponse::from).toList();
    }

    @Cacheable(cacheNames = "access", key = "#customerId")
    public List<AccessResponse> access(Long customerId) {
        requireCustomer(customerId);
        return accesses.findByCustomerIdOrderByIdDesc(customerId).stream()
                .map(AccessResponse::from).toList();
    }

    public List<DownloadResponse> downloads(Long customerId, Long productId) {
        requireCustomer(customerId);
        catalog.require(productId);
        if (!accesses.existsByCustomerIdAndProductId(customerId, productId)) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Product access required");
        }
        return catalog.requireFiles(productId).stream().map(DownloadResponse::from).toList();
    }

    private Customer requireCustomer(Long id) {
        return customers.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Customer not found"));
    }
}
