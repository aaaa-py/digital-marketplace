package com.example.digitalmarketplace.dto.response;

import com.example.digitalmarketplace.entity.ProductFile;

public record DownloadResponse(Long id, Long productId, String fileName, String fileType, String fileUrl) {
    public static DownloadResponse from(ProductFile file) {
        return new DownloadResponse(file.id(), file.productId(), file.fileName(), file.fileType(), file.fileUrl());
    }
}
