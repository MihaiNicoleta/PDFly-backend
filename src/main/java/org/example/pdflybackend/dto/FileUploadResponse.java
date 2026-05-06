package org.example.pdflybackend.dto;

public record FileUploadResponse(
        String fileId,
        String originalFileName,
        long size,
        String contentType
) {
}