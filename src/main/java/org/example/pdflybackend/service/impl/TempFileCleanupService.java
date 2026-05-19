package org.example.pdflybackend.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.FileTime;
import java.time.Instant;

@Slf4j
@Service
public class TempFileCleanupService {

    private final Path storagePath;

    public TempFileCleanupService(
            @Value("${pdfly.storage.path}") String storagePath
    ) {
        this.storagePath = Path.of(storagePath);
    }

    @Scheduled(fixedRate = 15 * 60 * 1000)
    public void cleanupOldFiles() {

        if (!Files.exists(storagePath)) {
            return;
        }

        Instant cutoff = Instant.now().minusSeconds(15 * 60);

        try (DirectoryStream<Path> paths = Files.newDirectoryStream(storagePath)) {

            for (Path path : paths) {

                try {
                    FileTime lastModifiedTime =
                            Files.getLastModifiedTime(path);

                    if (lastModifiedTime.toInstant().isBefore(cutoff)) {

                        if (Files.isDirectory(path)) {
                            deleteDirectory(path);
                        } else {
                            Files.deleteIfExists(path);
                        }

                        log.info("Deleted old temp resource: {}", path);
                    }

                } catch (Exception ex) {
                    log.warn("Failed to cleanup path: {}", path, ex);
                }
            }

        } catch (IOException ex) {
            log.error("Failed to scan storage directory", ex);
        }
    }

    private void deleteDirectory(Path directory) throws IOException {

        try (var paths = Files.walk(directory)) {

            paths.sorted(java.util.Comparator.reverseOrder())
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ignored) {
                        }
                    });
        }
    }
}