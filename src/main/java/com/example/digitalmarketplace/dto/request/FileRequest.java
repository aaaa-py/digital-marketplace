package com.example.digitalmarketplace.dto.request;

import jakarta.validation.constraints.*;
import org.hibernate.validator.constraints.URL;

public record FileRequest(
        @NotBlank @Size(max = 255) String fileName,
        @NotBlank @Size(max = 120) String fileType,
        @NotBlank @Size(max = 2048) @URL(protocol = "https")
        @Pattern(regexp = "https://[^/\\s]+/\\S+", message = "must be an HTTPS file link") String fileUrl) {}
