package com.example.digitalmarketplace.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "product_files")
public class ProductFile {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(optional = false)
    private DigitalProduct product;
    private String fileName;
    private String fileType;
    private String fileUrl;

    protected ProductFile() {}

    public ProductFile(DigitalProduct product, String fileName, String fileType, String fileUrl) {
        this.product = product;
        this.fileName = fileName;
        this.fileType = fileType;
        this.fileUrl = fileUrl;
    }

    public Long id() { return id; }
    public Long productId() { return product.id(); }
    public String fileName() { return fileName; }
    public String fileType() { return fileType; }
    public String fileUrl() { return fileUrl; }
}
