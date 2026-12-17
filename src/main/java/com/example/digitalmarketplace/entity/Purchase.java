package com.example.digitalmarketplace.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "purchases")
public class Purchase {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private Customer customer;
    @ManyToOne(optional = false)
    private DigitalProduct product;
    @Column(precision = 12, scale = 2)
    private BigDecimal price;
    private Instant purchaseDate;
    @Enumerated(EnumType.STRING)
    private PurchaseStatus status;

    protected Purchase() {}

    public Purchase(Customer customer, DigitalProduct product) {
        this.customer = customer;
        this.product = product;
        this.price = product.price();
        this.purchaseDate = Instant.now();
        this.status = PurchaseStatus.COMPLETED;
    }

    public Long id() { return id; }
    public Long customerId() { return customer.id(); }
    public Long productId() { return product.id(); }
    public Customer customer() { return customer; }
    public DigitalProduct product() { return product; }
    public BigDecimal price() { return price; }
    public Instant purchaseDate() { return purchaseDate; }
    public PurchaseStatus status() { return status; }
}
