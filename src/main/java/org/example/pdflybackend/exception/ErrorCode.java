package org.example.pdflybackend.exception;

import lombok.AllArgsConstructor;
import lombok.Getter;
import org.springframework.http.HttpStatus;

@AllArgsConstructor
@Getter
public enum ErrorCode {

    FILE_EMPTY(HttpStatus.BAD_REQUEST, "Uploaded file is empty"),
    INVALID_FILE_TYPE(HttpStatus.BAD_REQUEST, "Only PDF files are allowed"),
    FILE_SAVE_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save uploaded file"),
    FILE_NOT_FOUND(HttpStatus.NOT_FOUND, "File not found"),
    FILE_DOWNLOAD_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "Could not download file"),

    INVALID_REQUEST_BODY(HttpStatus.BAD_REQUEST, "Malformed request body"),
    INTERNAL_ERROR(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected server error"),
    PDF_COMPRESSION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "PDF compression failed"),
    GHOSTSCRIPT_NOT_AVAILABLE(HttpStatus.INTERNAL_SERVER_ERROR, "Ghostscript is not available"),
    PDF_CONVERSION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "PDF conversion failed"),
    INVALID_CONVERSION_FORMAT(HttpStatus.BAD_REQUEST, "Invalid conversion format"),
    PDF_PROTECTION_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "PDF protection failed"),
    PASSWORD_REQUIRED(HttpStatus.BAD_REQUEST, "Password is required"),
    OCR_FAILED(HttpStatus.INTERNAL_SERVER_ERROR, "OCR failed");

    private final HttpStatus status;
    private final String message;
}