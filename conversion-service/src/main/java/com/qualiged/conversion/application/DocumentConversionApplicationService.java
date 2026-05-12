package com.qualiged.conversion.application;

import com.qualiged.conversion.api.dto.ConvertDocumentRequest;
import com.qualiged.conversion.api.dto.ConvertDocumentResponse;
import com.qualiged.conversion.application.port.DocumentConversionEngine;
import com.qualiged.conversion.config.ConversionProperties;
import com.qualiged.conversion.exception.ConversionEngineException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

/**
 * Application layer: validates input, enforces policies, orchestrates the conversion engine.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DocumentConversionApplicationService {

    private final DocumentConversionEngine conversionEngine;
    private final ConversionProperties properties;

    public ConvertDocumentResponse convert(ConvertDocumentRequest request) {
        String targetFormat = request.getTargetFormat().trim();
        Path sourcePath = Paths.get(request.getSourcePath().trim()).normalize();

        if (!Files.isRegularFile(sourcePath)) {
            log.warn("Source file not found or not a regular file: {}", sourcePath);
            return ConvertDocumentResponse.failure(
                    "Fichier source introuvable ou inaccessible: " + sourcePath,
                    "SOURCE_NOT_FOUND");
        }

        String ext = extension(sourcePath).toLowerCase(Locale.ROOT);
        if (!conversionEngine.supports(ext, targetFormat)) {
            log.warn("Unsupported conversion: ext={}, target={}", ext, targetFormat);
            return ConvertDocumentResponse.failure(
                    "Conversion non supportée pour le moment (DOCX → PDF uniquement).",
                    "UNSUPPORTED_CONVERSION");
        }

        try {
            assertSourceAllowed(sourcePath);
        } catch (SecurityException e) {
            log.warn("Path policy violation: {}", sourcePath);
            return ConvertDocumentResponse.failure(e.getMessage(), "PATH_NOT_ALLOWED");
        } catch (IOException e) {
            log.error("Could not resolve source path", e);
            return ConvertDocumentResponse.failure(
                    "Impossible de valider le chemin source: " + e.getMessage(),
                    "SOURCE_PATH_ERROR");
        }

        Path outputRoot = Paths.get(properties.getOutputDirectory()).normalize().toAbsolutePath();
        try {
            Files.createDirectories(outputRoot);
        } catch (IOException e) {
            throw new ConversionEngineException("Impossible de créer le répertoire de sortie: " + outputRoot, e);
        }

        Path jobDir = outputRoot.resolve("job-" + UUID.randomUUID());

        try {
            Path pdfPath = conversionEngine.convert(sourcePath, jobDir);
            String absolute = pdfPath.toAbsolutePath().toString();
            return ConvertDocumentResponse.ok(absolute, "Conversion réussie");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ConversionEngineException("Conversion interrompue", e);
        } catch (IOException e) {
            throw new ConversionEngineException("Erreur d'E/S pendant la conversion: " + e.getMessage(), e);
        }
    }

    /**
     * Accepts an uploaded DOCX from the UI, writes it under the configured output directory,
     * runs DOCX→PDF conversion, returns PDF bytes and removes staging/job directories.
     */
    public byte[] convertUploadedDocxToPdf(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Fichier vide");
        }
        String original = file.getOriginalFilename();
        if (!StringUtils.hasText(original) || !original.toLowerCase(Locale.ROOT).endsWith(".docx")) {
            throw new IllegalArgumentException("Seuls les fichiers .docx sont acceptés pour la conversion PDF");
        }
        String safeName = sanitizeUploadFileName(original);
        Path outputRoot = Paths.get(properties.getOutputDirectory()).normalize().toAbsolutePath();
        try {
            Files.createDirectories(outputRoot);
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de préparer le répertoire de conversion", e);
        }

        String uploadId = UUID.randomUUID().toString();
        Path stagingDir = outputRoot.resolve("upload-" + uploadId);
        Path source = stagingDir.resolve(safeName);
        Path pdfPath = null;
        try {
            Files.createDirectories(stagingDir);
            Files.copy(file.getInputStream(), source, StandardCopyOption.REPLACE_EXISTING);

            ConvertDocumentResponse resp = convert(ConvertDocumentRequest.builder()
                    .sourcePath(source.toAbsolutePath().toString())
                    .targetFormat("PDF")
                    .build());
            if (!resp.isSuccess()) {
                throw new ConversionEngineException(resp.getMessage() != null ? resp.getMessage() : "Conversion refusée");
            }
            pdfPath = Paths.get(resp.getOutputPath());
            return Files.readAllBytes(pdfPath);
        } catch (IOException e) {
            throw new UncheckedIOException("Lecture ou écriture impossible pendant la conversion", e);
        } finally {
            deleteDirectoryQuietly(stagingDir);
            if (pdfPath != null) {
                deleteDirectoryQuietly(pdfPath.getParent());
            }
        }
    }

    private static String sanitizeUploadFileName(String name) {
        String base = Paths.get(name).getFileName().toString();
        if (!base.toLowerCase(Locale.ROOT).endsWith(".docx")) {
            base = base + ".docx";
        }
        String cleaned = base.replaceAll("[^a-zA-Z0-9._\\-]", "_");
        if (cleaned.length() > 180) {
            cleaned = cleaned.substring(0, 176) + ".docx";
        }
        return cleaned;
    }

    private static void deleteDirectoryQuietly(Path dir) {
        if (dir == null || !Files.exists(dir)) {
            return;
        }
        try {
            Files.walk(dir)
                    .sorted((a, b) -> b.compareTo(a))
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                            // best-effort cleanup
                        }
                    });
        } catch (IOException ignored) {
            // best-effort
        }
    }

    private void assertSourceAllowed(Path sourcePath) throws IOException {
        var roots = properties.getAllowedSourceRoots();
        if (roots == null || roots.isEmpty()) {
            return;
        }
        Path realSource = sourcePath.toRealPath();
        for (String root : roots) {
            if (!StringUtils.hasText(root)) {
                continue;
            }
            Path realRoot = Paths.get(root.trim()).toAbsolutePath().normalize().toRealPath();
            if (realSource.startsWith(realRoot)) {
                return;
            }
        }
        throw new SecurityException(
                "Le chemin source n'est pas sous un répertoire autorisé (conversion.allowed-source-roots).");
    }

    private static String extension(Path path) {
        String name = path.getFileName().toString();
        int i = name.lastIndexOf('.');
        return i >= 0 ? name.substring(i) : "";
    }
}
