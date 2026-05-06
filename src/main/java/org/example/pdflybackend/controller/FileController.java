package org.example.pdflybackend.controller;

import org.example.pdflybackend.dto.FileUploadResponse;
import org.example.pdflybackend.service.IFileStorageService;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.net.MalformedURLException;
import java.nio.file.Path;

@RestController
@RequestMapping("/api/files")
public class FileController {

    private final IFileStorageService fileStorageService;

    public FileController(IFileStorageService fileStorageService) {
        this.fileStorageService = fileStorageService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public FileUploadResponse uploadPdf(@RequestParam("file") MultipartFile file) {
        return fileStorageService.storePdf(file);
    }

    @GetMapping("/{fileId}/download")
    public ResponseEntity<Resource> downloadPdf(@PathVariable String fileId) throws MalformedURLException {
        Path filePath = fileStorageService.getPdfPath(fileId);
        Resource resource = new UrlResource(filePath.toUri());

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileId + ".pdf\"")
                .body(resource);
    }
}