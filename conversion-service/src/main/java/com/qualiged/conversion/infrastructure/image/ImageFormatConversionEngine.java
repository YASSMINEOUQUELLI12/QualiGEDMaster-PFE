package com.qualiged.conversion.infrastructure.image;

import com.qualiged.conversion.application.port.DocumentConversionEngine;
import com.qualiged.conversion.exception.ConversionEngineException;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

/**
 * Conversion image ↔ image (JPG ↔ PNG) via ImageIO.
 */
@Component
public class ImageFormatConversionEngine implements DocumentConversionEngine {

    private static final Set<String> IMAGE_SOURCES = Set.of(".jpg", ".jpeg", ".png");

    @Override
    public boolean supports(String sourceExtension, String targetFormat) {
        if (sourceExtension == null || targetFormat == null) {
            return false;
        }
        String source = sourceExtension.toLowerCase(Locale.ROOT);
        String target = targetFormat.trim().toUpperCase(Locale.ROOT);
        if (!IMAGE_SOURCES.contains(source)) {
            return false;
        }
        if (".png".equals(source)) {
            return "JPG".equals(target) || "JPEG".equals(target);
        }
        if (".jpg".equals(source) || ".jpeg".equals(source)) {
            return "PNG".equals(target);
        }
        return false;
    }

    @Override
    public Path convert(Path sourceFile, Path jobOutputDirectory, String targetFormat) throws IOException {
        Files.createDirectories(jobOutputDirectory);
        String target = targetFormat.trim().toLowerCase(Locale.ROOT);
        if ("jpeg".equals(target)) {
            target = "jpg";
        }
        String baseName = fileNameWithoutExtension(sourceFile.getFileName().toString());
        Path expected = jobOutputDirectory.resolve(baseName + "." + target).normalize().toAbsolutePath();

        BufferedImage image = ImageIO.read(sourceFile.toFile());
        if (image == null) {
            throw new ConversionEngineException("Impossible de lire l'image source: " + sourceFile);
        }
        String formatName = "jpg".equals(target) ? "jpg" : "png";
        if (!ImageIO.write(image, formatName, expected.toFile())) {
            throw new ConversionEngineException("Écriture image impossible vers " + expected);
        }
        return expected;
    }

    private static String fileNameWithoutExtension(String name) {
        int i = name.lastIndexOf('.');
        return i > 0 ? name.substring(0, i) : name;
    }
}
