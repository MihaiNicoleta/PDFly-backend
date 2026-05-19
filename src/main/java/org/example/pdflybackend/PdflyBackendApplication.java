package org.example.pdflybackend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class PdflyBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(PdflyBackendApplication.class, args);
    }

}
