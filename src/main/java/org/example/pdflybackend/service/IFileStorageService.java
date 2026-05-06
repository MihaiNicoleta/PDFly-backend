package org.example.pdflybackend.service;

import org.example.pdflybackend.dto.FileUploadResponse;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;

public interface IFileStorageService {

    FileUploadResponse storePdf(MultipartFile file);

    Path getPdfPath(String fileId);
}