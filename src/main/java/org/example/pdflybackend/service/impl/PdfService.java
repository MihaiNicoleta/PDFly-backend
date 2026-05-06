package org.example.pdflybackend.service.impl;

import org.example.pdflybackend.exception.BusinessException;
import org.example.pdflybackend.exception.ErrorCode;
import org.example.pdflybackend.exception.ErrorModel;
import org.example.pdflybackend.service.IPdfService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.*;
import java.util.List;
import java.util.UUID;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.encryption.AccessPermission;
import org.apache.pdfbox.pdmodel.encryption.StandardProtectionPolicy;

@Service
public class PdfService implements IPdfService {

    private final Path storagePath;
    private final String tesseractCommand;
    private final String ghostscriptCommand;

    public PdfService(
            @Value("${pdfly.storage.path}") String storagePath,
            @Value("${pdfly.ghostscript.command}") String ghostscriptCommand,
            @Value("${pdfly.tesseract.command}") String tesseractCommand
    ) {
        this.storagePath = Path.of(storagePath);
        this.ghostscriptCommand = ghostscriptCommand;
        this.tesseractCommand = tesseractCommand;
        createStorageDirectory();
    }

    @Override
    public Path compressPdf(MultipartFile file) {
        validatePdf(file);

        Path inputPath = storagePath.resolve(UUID.randomUUID() + "-input.pdf");
        Path outputPath = storagePath.resolve(UUID.randomUUID() + "-compressed.pdf");

        try {
            file.transferTo(inputPath);
            runGhostscriptCompression(inputPath, outputPath);

            if (!Files.exists(outputPath) || Files.size(outputPath) == 0) {
                throw new BusinessException(List.of(new ErrorModel(ErrorCode.PDF_COMPRESSION_FAILED)));
            }

            return outputPath;
        } catch (IOException | InterruptedException ex) {
            throw new BusinessException(List.of(new ErrorModel(ErrorCode.PDF_COMPRESSION_FAILED)));
        } finally {
            deleteQuietly(inputPath);
        }
    }

    @Override
    public Path convertPdfToImages(MultipartFile file, String format) {
        validatePdf(file);

        String normalizedFormat = normalizeImageFormat(format);

        Path workDir = storagePath.resolve(UUID.randomUUID().toString());
        Path inputPath = workDir.resolve("input.pdf");
        Path outputPattern = workDir.resolve("page-%03d." + normalizedFormat);
        Path zipPath = storagePath.resolve(UUID.randomUUID() + "-converted.zip");

        try {
            Files.createDirectories(workDir);
            file.transferTo(inputPath);

            runGhostscriptImageConversion(inputPath, outputPattern, normalizedFormat);
            zipConvertedImages(workDir, zipPath, normalizedFormat);

            if (!Files.exists(zipPath) || Files.size(zipPath) == 0) {
                throw new BusinessException(List.of(new ErrorModel(ErrorCode.PDF_CONVERSION_FAILED)));
            }

            return zipPath;
        } catch (IOException | InterruptedException ex) {
            throw new BusinessException(List.of(new ErrorModel(ErrorCode.PDF_CONVERSION_FAILED)));
        } finally {
            deleteDirectoryQuietly(workDir);
        }
    }

    private void runGhostscriptCompression(Path inputPath, Path outputPath) throws IOException, InterruptedException {
        ProcessBuilder processBuilder = new ProcessBuilder(
                ghostscriptCommand,
                "-sDEVICE=pdfwrite",
                "-dCompatibilityLevel=1.4",
                "-dPDFSETTINGS=/ebook",
                "-dNOPAUSE",
                "-dQUIET",
                "-dBATCH",
                "-sOutputFile=" + outputPath.toAbsolutePath(),
                inputPath.toAbsolutePath().toString()
        );

        Process process = processBuilder.start();
        int exitCode = process.waitFor();

        if (exitCode != 0) {
            throw new BusinessException(List.of(new ErrorModel(ErrorCode.PDF_COMPRESSION_FAILED)));
        }
    }

    private void runGhostscriptImageConversion(Path inputPath, Path outputPattern, String format) throws IOException, InterruptedException {
        String device = format.equals("png") ? "png16m" : "jpeg";

        ProcessBuilder processBuilder = new ProcessBuilder(
                ghostscriptCommand,
                "-dNOPAUSE",
                "-dBATCH",
                "-dQUIET",
                "-sDEVICE=" + device,
                "-r200",
                "-sOutputFile=" + outputPattern.toAbsolutePath(),
                inputPath.toAbsolutePath().toString()
        );

        Process process = processBuilder.start();
        int exitCode = process.waitFor();

        if (exitCode != 0) {
            throw new BusinessException(List.of(new ErrorModel(ErrorCode.PDF_CONVERSION_FAILED)));
        }
    }

    private void zipConvertedImages(Path workDir, Path zipPath, String format) throws IOException {
        try (ZipOutputStream zipOutputStream = new ZipOutputStream(Files.newOutputStream(zipPath));
             DirectoryStream<Path> files = Files.newDirectoryStream(workDir, "*." + format)) {

            boolean hasFiles = false;

            for (Path imagePath : files) {
                hasFiles = true;
                ZipEntry entry = new ZipEntry(imagePath.getFileName().toString());
                zipOutputStream.putNextEntry(entry);
                Files.copy(imagePath, zipOutputStream);
                zipOutputStream.closeEntry();
            }

            if (!hasFiles) {
                throw new BusinessException(List.of(new ErrorModel(ErrorCode.PDF_CONVERSION_FAILED)));
            }
        }
    }

    private String normalizeImageFormat(String format) {
        if (format == null) {
            throw new BusinessException(List.of(new ErrorModel(ErrorCode.INVALID_CONVERSION_FORMAT)));
        }

        String normalized = format.trim().toLowerCase();

        if (!normalized.equals("jpg") && !normalized.equals("jpeg") && !normalized.equals("png")) {
            throw new BusinessException(List.of(new ErrorModel(ErrorCode.INVALID_CONVERSION_FORMAT)));
        }

        return normalized.equals("jpeg") ? "jpg" : normalized;
    }

    private void validatePdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(List.of(new ErrorModel(ErrorCode.FILE_EMPTY)));
        }

        String contentType = file.getContentType();

        if (contentType == null || !contentType.equalsIgnoreCase("application/pdf")) {
            throw new BusinessException(List.of(new ErrorModel(ErrorCode.INVALID_FILE_TYPE)));
        }
    }

    private void createStorageDirectory() {
        try {
            Files.createDirectories(storagePath);
        } catch (IOException ex) {
            throw new BusinessException(List.of(new ErrorModel(ErrorCode.FILE_SAVE_FAILED)));
        }
    }

    private void deleteQuietly(Path path) {
        try {
            Files.deleteIfExists(path);
        } catch (IOException ignored) {
        }
    }

    private void deleteDirectoryQuietly(Path directory) {
        if (directory == null || !Files.exists(directory)) {
            return;
        }

        try {
            Files.walk(directory)
                    .sorted((a, b) -> b.compareTo(a))
                    .forEach(this::deleteQuietly);
        } catch (IOException ignored) {
        }
    }

    @Override
    public Path protectPdf(MultipartFile file, String password) {
        validatePdf(file);
        validatePassword(password);

        Path inputPath = storagePath.resolve(UUID.randomUUID() + "-input.pdf");
        Path outputPath = storagePath.resolve(UUID.randomUUID() + "-protected.pdf");

        try {
            file.transferTo(inputPath);

            try (PDDocument document = Loader.loadPDF(inputPath.toFile())) {
                AccessPermission accessPermission = new AccessPermission();

                accessPermission.setCanPrint(true);
                accessPermission.setCanModify(false);
                accessPermission.setCanExtractContent(false);
                accessPermission.setCanModifyAnnotations(false);
                accessPermission.setCanFillInForm(false);

                StandardProtectionPolicy protectionPolicy =
                        new StandardProtectionPolicy(password, password, accessPermission);

                protectionPolicy.setEncryptionKeyLength(256);
                protectionPolicy.setPermissions(accessPermission);

                document.protect(protectionPolicy);
                document.save(outputPath.toFile());
            }

            if (!Files.exists(outputPath) || Files.size(outputPath) == 0) {
                throw new BusinessException(List.of(new ErrorModel(ErrorCode.PDF_PROTECTION_FAILED)));
            }

            return outputPath;
        } catch (IOException ex) {
            throw new BusinessException(List.of(new ErrorModel(ErrorCode.PDF_PROTECTION_FAILED)));
        } finally {
            deleteQuietly(inputPath);
        }
    }

    @Override
    public String extractTextWithOcr(MultipartFile file) {
        validatePdf(file);

        Path workDir = storagePath.resolve(UUID.randomUUID().toString());
        Path inputPath = workDir.resolve("input.pdf");
        Path outputPattern = workDir.resolve("page-%03d.png");

        try {
            Files.createDirectories(workDir);
            file.transferTo(inputPath);

            convertPdfToPngForOcr(inputPath, outputPattern);

            StringBuilder result = new StringBuilder();

            try (DirectoryStream<Path> images = Files.newDirectoryStream(workDir, "*.png")) {
                for (Path imagePath : images) {
                    String pageText = runTesseract(imagePath);

                    if (!pageText.isBlank()) {
                        result.append(pageText).append("\n\n");
                    }
                }
            }

            if (result.toString().isBlank()) {
                return "No text could be extracted from this PDF.";
            }

            return result.toString().trim();

        } catch (IOException | InterruptedException ex) {
            throw new BusinessException(List.of(new ErrorModel(ErrorCode.OCR_FAILED)));
        } finally {
            deleteDirectoryQuietly(workDir);
        }
    }

    private void convertPdfToPngForOcr(Path inputPath, Path outputPattern)
            throws IOException, InterruptedException {

        ProcessBuilder processBuilder = new ProcessBuilder(
                ghostscriptCommand,
                "-dNOPAUSE",
                "-dBATCH",
                "-dQUIET",
                "-sDEVICE=png16m",
                "-r300",
                "-sOutputFile=" + outputPattern.toAbsolutePath(),
                inputPath.toAbsolutePath().toString()
        );

        Process process = processBuilder.start();
        int exitCode = process.waitFor();

        if (exitCode != 0) {
            throw new BusinessException(List.of(new ErrorModel(ErrorCode.OCR_FAILED)));
        }
    }

    private String runTesseract(Path imagePath) throws IOException, InterruptedException {
        ProcessBuilder processBuilder = new ProcessBuilder(
                tesseractCommand,
                imagePath.toAbsolutePath().toString(),
                "stdout",
                "-l",
                "eng"
        );

        Process process = processBuilder.start();

        String output = new String(process.getInputStream().readAllBytes());
        String error = new String(process.getErrorStream().readAllBytes());

        int exitCode = process.waitFor();

        if (exitCode != 0) {
            throw new BusinessException(List.of(new ErrorModel(ErrorCode.OCR_FAILED)));
        }

        return output;
    }

    private void validatePassword(String password) {
        if (password == null || password.isBlank()) {
            throw new BusinessException(List.of(new ErrorModel(ErrorCode.PASSWORD_REQUIRED)));
        }
    }
}