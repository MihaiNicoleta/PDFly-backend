package org.example.pdflybackend.service;

import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Path;

public interface IPdfService {

    Path compressPdf(MultipartFile file);

    Path convertPdfToImages(MultipartFile file, String format);

    Path protectPdf(MultipartFile file, String password);

    String extractTextWithOcr(MultipartFile file);

    void deleteDirectoryQuietly(Path directory);
    File convertPdfToDocx(MultipartFile file);
}