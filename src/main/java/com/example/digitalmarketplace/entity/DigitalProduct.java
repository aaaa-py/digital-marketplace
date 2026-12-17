package com.example.digitalmarketplace.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "digital_products")
public class DigitalProduct {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String description;
    private String category;
    @Column(precision = 12, scale = 2)
    private BigDecimal price;
    private String version;

    @OneToMany(mappedBy = "product")
    private List<ProductFile> files = new ArrayList<>();

    protected DigitalProduct() {}

    public DigitalProduct(String name, String description, String category, BigDecimal price, String version) {
        update(name, description, category, price, version);
    }

    public void update(String name, String description, String category, BigDecimal price, String version) {
        this.name = name;
        this.description = description;
        this.category = category;
        this.price = price;
        this.version = version;
    }

    public Long id() { return id; }
    public String name() { return name; }
    public String description() { return description; }
    public String category() { return category; }
    public BigDecimal price() { return price; }
    public String version() { return version; }
}
