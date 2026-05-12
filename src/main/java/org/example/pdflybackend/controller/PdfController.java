package org.example.pdflybackend.controller;

import org.example.pdflybackend.service.IPdfService;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.core.io.ByteArrayResource;

import java.io.File;
import java.nio.file.Files;
import java.net.MalformedURLException;
import java.nio.file.Path;

@RestController
@RequestMapping("/api/pdf")
public class PdfController {

    private final IPdfService pdfService;

    public PdfController(IPdfService pdfService) {
        this.pdfService = pdfService;
    }

    @PostMapping(value = "/compress", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Resource> compressPdf(@RequestParam("file") MultipartFile file) throws MalformedURLException {
        Path compressedFilePath = pdfService.compressPdf(file);
        Resource resource = new UrlResource(compressedFilePath.toUri());

        String fileName = "compressed-" + safeFileName(file.getOriginalFilename(), "document.pdf");

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(getFileSize(compressedFilePath))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .body(resource);
    }

    @PostMapping(value = "/convert", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<?> convertPdf(
            @RequestParam("file") MultipartFile file,
            @RequestParam("format") String format
    ) throws Exception {

        // PDF -> DOCX
        if ("docx".equalsIgnoreCase(format)) {
            File docxFile = null;

            try {
                docxFile = pdfService.convertPdfToDocx(file);

                byte[] bytes = Files.readAllBytes(docxFile.toPath());

                String originalName = safeFileName(file.getOriginalFilename(), "document.pdf")
                        .replace(".pdf", "")
                        .replace(".PDF", "");

                String fileName = originalName + ".docx";

                return ResponseEntity.ok()
                        .contentType(MediaType.parseMediaType(
                                "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                        ))
                        .contentLength(bytes.length)
                        .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                        .body(new ByteArrayResource(bytes));

            } finally {
                if (docxFile != null) {
                    Path tempDir = docxFile.toPath().getParent();
                    pdfService.deleteDirectoryQuietly(tempDir);
                }
            }
        }
        // PDF -> JPG / PNG
        Path convertedZipPath = pdfService.convertPdfToImages(file, format);

        Resource resource = new UrlResource(convertedZipPath.toUri());

        String originalName = safeFileName(
                file.getOriginalFilename(),
                "document.pdf"
        )
                .replace(".pdf", "")
                .replace(".PDF", "");

        String fileName =
                originalName + "-" + format.toLowerCase() + ".zip";

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .contentLength(getFileSize(convertedZipPath))
                .header(
                        HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + fileName + "\""
                )
                .body(resource);
    }

    private long getFileSize(Path path) {
        try {
            return Files.size(path);
        } catch (Exception ex) {
            return -1;
        }
    }

    private String safeFileName(String fileName, String fallback) {
        if (fileName == null || fileName.isBlank()) {
            return fallback;
        }

        return Path.of(fileName).getFileName().toString();
    }

    @PostMapping(value = "/protect", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Resource> protectPdf(
            @RequestParam("file") MultipartFile file,
            @RequestParam("password") String password
    ) throws MalformedURLException {
        Path protectedFilePath = pdfService.protectPdf(file, password);
        Resource resource = new UrlResource(protectedFilePath.toUri());

        String fileName = "protected-" + safeFileName(file.getOriginalFilename(), "document.pdf");

        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .contentLength(getFileSize(protectedFilePath))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .body(resource);
    }

    @PostMapping(value = "/ocr", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<String> extractTextWithOcr(@RequestParam("file") MultipartFile file) {
        String text = pdfService.extractTextWithOcr(file);

        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_PLAIN)
                .body(text);
    }

}