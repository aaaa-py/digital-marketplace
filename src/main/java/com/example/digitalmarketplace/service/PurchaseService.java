package com.example.digitalmarketplace.service;

import com.example.digitalmarketplace.dto.request.CustomerRequest;
import com.example.digitalmarketplace.dto.request.PurchaseRequest;
import com.example.digitalmarketplace.dto.response.AccessResponse;
import com.example.digitalmarketplace.dto.response.CustomerResponse;
import com.example.digitalmarketplace.dto.response.DownloadResponse;
import com.example.digitalmarketplace.dto.response.PurchaseResponse;
import com.example.digitalmarketplace.entity.Customer;
import com.example.digitalmarketplace.entity.DigitalProduct;
import com.example.digitalmarketplace.entity.ProductAccess;
import com.example.digitalmarketplace.entity.Purchase;
import com.example.digitalmarketplace.entity.PurchaseStatus;
import com.example.digitalmarketplace.exception.ApiException;
import com.example.digitalmarketplace.repository.CustomerRepository;
import com.example.digitalmarketplace.repository.ProductAccessRepository;
import com.example.digitalmarketplace.repository.PurchaseRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;

@Service
public class PurchaseService {
    private final CatalogService catalog;
    private final CustomerRepository customers;
    private final PurchaseRepository purchases;
    private final ProductAccessRepository accesses;

    public PurchaseService(CatalogService catalog, CustomerRepository customers,
                           PurchaseRepository purchases, ProductAccessRepository accesses) {
        this.catalog = catalog;
        this.customers = customers;
        this.purchases = purchases;
        this.accesses = accesses;
    }

    public CustomerResponse createCustomer(CustomerRequest request) {
        synchronized (catalog) {
            String email = request.email().toLowerCase(Locale.ROOT);
            if (customers.existsByEmail(email)) {
                throw new ApiException(HttpStatus.CONFLICT, "Email is already registered");
            }
            return CustomerResponse.from(customers.save(new Customer(null, request.name().strip(), email)));
        }
    }

    public CustomerResponse customer(Long id) {
        synchronized (catalog) {
            return CustomerResponse.from(requireCustomer(id));
        }
    }

    @org.springframework.transaction.annotation.Transactional
    public PurchaseResponse buy(PurchaseRequest request) {
        // Serialize the in-memory purchases while PostgreSQL protects the product row.
        synchronized (catalog) {
            Customer customer = requireCustomer(request.customerId());
            DigitalProduct product = catalog.lockProduct(request.productId());
            if (purchases.existsByCustomerIdAndProductId(customer.id(), product.id())) {
                throw new ApiException(HttpStatus.CONFLICT, "Product already purchased");
            }

            Purchase purchase = purchases.save(new Purchase(null, customer.id(), product.id(),
                    product.price(), Instant.now(), PurchaseStatus.COMPLETED));
            accesses.save(new ProductAccess(null, purchase.id(), customer.id(), product.id(), Instant.now()));
            return PurchaseResponse.from(purchase);
        }
    }

    public PurchaseResponse purchase(Long id) {
        synchronized (catalog) {
            return purchases.findById(id).map(PurchaseResponse::from)
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Purchase not found"));
        }
    }

    public List<PurchaseResponse> history(Long customerId) {
        synchronized (catalog) {
            requireCustomer(customerId);
            return purchases.findByCustomerIdOrderByIdDesc(customerId).stream()
                    .map(PurchaseResponse::from).toList();
        }
    }

    public List<AccessResponse> access(Long customerId) {
        synchronized (catalog) {
            requireCustomer(customerId);
            return accesses.findByCustomerIdOrderByIdDesc(customerId).stream()
                    .map(AccessResponse::from).toList();
        }
    }

    public List<DownloadResponse> downloads(Long customerId, Long productId) {
        synchronized (catalog) {
            requireCustomer(customerId);
            catalog.require(productId);
            if (!accesses.existsByCustomerIdAndProductId(customerId, productId)) {
                throw new ApiException(HttpStatus.FORBIDDEN, "Product access required");
            }
            return catalog.requireFiles(productId).stream().map(DownloadResponse::from).toList();
        }
    }

    private Customer requireCustomer(Long id) {
        return customers.findById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Customer not found"));
    }
}
