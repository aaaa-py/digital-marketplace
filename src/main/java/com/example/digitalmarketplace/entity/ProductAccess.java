package com.example.digitalmarketplace.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "product_accesses")
public class ProductAccess {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @OneToOne(optional = false)
    private Purchase purchase;
    @ManyToOne(optional = false)
    private Customer customer;
    @ManyToOne(optional = false)
    private DigitalProduct product;
    private Instant grantedAt;

    protected ProductAccess() {}

    public ProductAccess(Purchase purchase) {
        this.purchase = purchase;
        this.customer = purchase.customer();
        this.product = purchase.product();
        this.grantedAt = Instant.now();
    }

    public Long id() { return id; }
    public Long purchaseId() { return purchase.id(); }
    public Long customerId() { return customer.id(); }
    public Long productId() { return product.id(); }
    public Instant grantedAt() { return grantedAt; }
}
