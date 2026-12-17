package com.example.digitalmarketplace.dto.response;

import com.example.digitalmarketplace.entity.ProductFile;

public record FileMetadata(Long id, Long productId, String fileName, String fileType) {
    public static FileMetadata from(ProductFile file) {
        return new FileMetadata(file.id(), file.productId(), file.fileName(), file.fileType());
    }
}
