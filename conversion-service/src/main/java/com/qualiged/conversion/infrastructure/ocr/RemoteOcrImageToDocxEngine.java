package com.qualiged.conversion.infrastructure.ocr;

import com.qualiged.conversion.application.port.DocumentConversionEngine;
import com.qualiged.conversion.config.ConversionProperties;
import com.qualiged.conversion.exception.ConversionEngineException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Délègue image→DOCX (OCR) au microservice {@code ocr-service}.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RemoteOcrImageToDocxEngine implements DocumentConversionEngine {

    private final RestClient ocrRestClient;
    private final ConversionProperties properties;

    @Override
    public boolean supports(String sourceExtension, String targetFormat) {
        if (sourceExtension == null || targetFormat == null) {
            return false;
        }
        String ext = sourceExtension.toLowerCase(Locale.ROOT);
        String target = targetFormat.trim().toUpperCase(Locale.ROOT);
        return (".jpg".equals(ext) || ".jpeg".equals(ext) || ".png".equals(ext)) && "DOCX".equals(target);
    }

    @Override
    public Path convert(Path sourceFile, Path jobOutputDirectory, String targetFormat) throws IOException {
        Files.createDirectories(jobOutputDirectory);
        String baseName = fileNameWithoutExtension(sourceFile.getFileName().toString());
        Path docxPath = jobOutputDirectory.resolve(baseName + ".docx").normalize().toAbsolutePath();

        MultipartBodyBuilder body = new MultipartBodyBuilder();
        body.part("file", new FileSystemResource(sourceFile.toFile()))
                .filename(sourceFile.getFileName().toString());
        body.part("targetFormat", "DOCX");

        try {
            byte[] bytes = ocrRestClient.post()
                    .uri("/ocr/convert-upload")
                    .body(body.build())
                    .retrieve()
                    .body(byte[].class);
            if (bytes == null || bytes.length == 0) {
                throw new ConversionEngineException("Réponse vide du service OCR.");
            }
            Files.write(docxPath, bytes);
            log.info("Image→DOCX (OCR distant) terminé: {}", docxPath);
            return docxPath;
        } catch (RestClientResponseException ex) {
            String detail = ex.getResponseBodyAsString(StandardCharsets.UTF_8);
            if (detail == null || detail.isBlank()) {
                detail = ex.getStatusCode() + " " + ex.getStatusText();
            }
            log.error("ocr-service error: status={}, body={}", ex.getStatusCode(), truncate(detail));
            throw new ConversionEngineException("Service OCR indisponible ou erreur: " + truncate(detail));
        } catch (org.springframework.web.client.ResourceAccessException ex) {
            throw new ConversionEngineException(
                    "Impossible de joindre le service OCR à " + properties.getOcrServiceBaseUrl()
                            + ". Vérifiez qu'il est démarré (Docker: ocr-service, port 8087).",
                    ex);
        }
    }

    private static String fileNameWithoutExtension(String name) {
        int i = name.lastIndexOf('.');
        return i > 0 ? name.substring(0, i) : name;
    }

    private static String truncate(String s) {
        if (s == null) {
            return "";
        }
        return s.length() > 2000 ? s.substring(0, 2000) + "…" : s;
    }
}
