package org.example.pdflybackend.service.impl;

import org.example.pdflybackend.dto.FileUploadResponse;
import org.example.pdflybackend.exception.BusinessException;
import org.example.pdflybackend.exception.ErrorCode;
import org.example.pdflybackend.exception.ErrorModel;
import org.example.pdflybackend.service.IFileStorageService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@Service
public class FileStorageService implements IFileStorageService {

    private final Path storagePath;

    public FileStorageService(@Value("${pdfly.storage.path}") String storagePath) {
        this.storagePath = Path.of(storagePath);
        createStorageDirectory();
    }

    @Override
    public FileUploadResponse storePdf(MultipartFile file) {
        validateFile(file);

        String originalFileName = normalizeFileName(file.getOriginalFilename());
        String fileId = UUID.randomUUID().toString();
        String storedFileName = fileId + ".pdf";

        Path destination = storagePath.resolve(storedFileName);

        try {
            file.transferTo(destination);
        } catch (IOException ex) {
            throw new BusinessException(List.of(new ErrorModel(ErrorCode.FILE_SAVE_FAILED)));
        }

        return new FileUploadResponse(
                fileId,
                originalFileName,
                file.getSize(),
                file.getContentType()
        );
    }

    @Override
    public Path getPdfPath(String fileId) {
        Path filePath = storagePath.resolve(fileId + ".pdf");

        if (!Files.exists(filePath)) {
            throw new BusinessException(List.of(new ErrorModel(ErrorCode.FILE_NOT_FOUND)));
        }

        return filePath;
    }

    private void createStorageDirectory() {
        try {
            Files.createDirectories(storagePath);
        } catch (IOException ex) {
            throw new BusinessException(List.of(new ErrorModel(ErrorCode.FILE_SAVE_FAILED)));
        }
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(List.of(new ErrorModel(ErrorCode.FILE_EMPTY)));
        }

        String contentType = file.getContentType();

        if (contentType == null || !contentType.equalsIgnoreCase("application/pdf")) {
            throw new BusinessException(List.of(new ErrorModel(ErrorCode.INVALID_FILE_TYPE)));
        }
    }

    private String normalizeFileName(String originalFileName) {
        if (originalFileName == null || originalFileName.isBlank()) {
            return "uploaded-file.pdf";
        }

        return Path.of(originalFileName).getFileName().toString().trim();
    }
}