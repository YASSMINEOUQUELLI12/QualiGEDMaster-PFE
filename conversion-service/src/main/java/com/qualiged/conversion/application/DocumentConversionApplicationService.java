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
                    "Conversion non supportée pour cette combinaison source / format cible.",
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
            Path outputPath = conversionEngine.convert(sourcePath, jobDir, targetFormat);
            String absolute = outputPath.toAbsolutePath().toString();
            return ConvertDocumentResponse.ok(absolute, "Conversion réussie");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ConversionEngineException("Conversion interrompue", e);
        } catch (IOException e) {
            throw new ConversionEngineException("Erreur d'E/S pendant la conversion: " + e.getMessage(), e);
        }
    }

    public record UploadedConversionResult(byte[] bytes, String outputFileName, String outputExtension) {}

    /**
     * Accepts an uploaded file from the UI and converts it to a target format.
     */
    public UploadedConversionResult convertUploadedFile(MultipartFile file, String targetFormat) {
        log.info("[Conversion] convert-upload — début name={}, size={}, target={}",
                file != null ? file.getOriginalFilename() : null,
                file != null ? file.getSize() : 0,
                targetFormat);
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Fichier vide");
        }
        String original = file.getOriginalFilename();
        if (!StringUtils.hasText(original)) {
            throw new IllegalArgumentException("Nom de fichier invalide");
        }
        String normalizedTarget = normalizeTargetFormat(targetFormat);
        String sourceExt = extension(Paths.get(original)).toLowerCase(Locale.ROOT);
        if (!conversionEngine.supports(sourceExt, normalizedTarget)) {
            log.warn("[Conversion] combinaison non supportée: {} → {}", sourceExt, normalizedTarget);
            throw new IllegalArgumentException("Conversion non supportée: " + sourceExt + " → " + normalizedTarget);
        }
        log.info("[Conversion] combinaison acceptée: {} → {}", sourceExt, normalizedTarget);
        String safeName = sanitizeUploadFileName(original, sourceExt);
        Path outputRoot = Paths.get(properties.getOutputDirectory()).normalize().toAbsolutePath();
        try {
            Files.createDirectories(outputRoot);
        } catch (IOException e) {
            throw new UncheckedIOException("Impossible de préparer le répertoire de conversion", e);
        }

        String uploadId = UUID.randomUUID().toString();
        Path stagingDir = outputRoot.resolve("upload-" + uploadId);
        Path source = stagingDir.resolve(safeName);
        Path outputPath = null;
        try {
            Files.createDirectories(stagingDir);
            Files.copy(file.getInputStream(), source, StandardCopyOption.REPLACE_EXISTING);
            log.info("[Conversion] fichier source copié dans {}", source);

            ConvertDocumentResponse resp = convert(ConvertDocumentRequest.builder()
                    .sourcePath(source.toAbsolutePath().toString())
                    .targetFormat(normalizedTarget)
                    .build());
            if (!resp.isSuccess()) {
                log.error("[Conversion] moteur a refusé: code={}, message={}", resp.getErrorCode(), resp.getMessage());
                throw new ConversionEngineException(resp.getMessage() != null ? resp.getMessage() : "Conversion refusée");
            }
            outputPath = Paths.get(resp.getOutputPath());
            String outputFileName = suggestOutputFileName(original, normalizedTarget);
            log.info("[Conversion] convert-upload — succès output={}, bytes={}",
                    outputFileName, Files.size(outputPath));
            return new UploadedConversionResult(
                    Files.readAllBytes(outputPath),
                    outputFileName,
                    normalizedTarget.toLowerCase(Locale.ROOT));
        } catch (IOException e) {
            throw new UncheckedIOException("Lecture ou écriture impossible pendant la conversion", e);
        } finally {
            deleteDirectoryQuietly(stagingDir);
            if (outputPath != null) {
                deleteDirectoryQuietly(outputPath.getParent());
            }
        }
    }

    private static String sanitizeUploadFileName(String name, String sourceExt) {
        String base = Paths.get(name).getFileName().toString();
        if (!StringUtils.hasText(sourceExt)) {
            sourceExt = ".bin";
        }
        if (!base.toLowerCase(Locale.ROOT).endsWith(sourceExt)) {
            base = base + sourceExt;
        }
        String cleaned = base.replaceAll("[^a-zA-Z0-9._\\-]", "_");
        if (cleaned.length() > 200) {
            String suffix = sourceExt.startsWith(".") ? sourceExt : "." + sourceExt;
            cleaned = cleaned.substring(0, 200 - suffix.length()) + suffix;
        }
        return cleaned;
    }

    private static String normalizeTargetFormat(String targetFormat) {
        if (!StringUtils.hasText(targetFormat)) {
            throw new IllegalArgumentException("Format cible obligatoire");
        }
        return targetFormat.trim().toUpperCase(Locale.ROOT);
    }

    private static String suggestOutputFileName(String originalName, String targetFormat) {
        String base = Paths.get(originalName).getFileName().toString();
        int i = base.lastIndexOf('.');
        if (i > 0) {
            base = base.substring(0, i);
        }
        return base + "." + targetFormat.toLowerCase(Locale.ROOT);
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
