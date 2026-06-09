package com.qualiged.conversion.infrastructure;

import com.qualiged.conversion.application.port.DocumentConversionEngine;
import com.qualiged.conversion.exception.ConversionEngineException;
import com.qualiged.conversion.infrastructure.image.EmbeddedImageDocxEngine;
import com.qualiged.conversion.infrastructure.image.ImageFormatConversionEngine;
import com.qualiged.conversion.infrastructure.libreoffice.LibreOfficeConversionEngine;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

/**
 * Chaîne de moteurs : ImageIO (JPG↔PNG), image intégrée→DOCX, LibreOffice (reste).
 */
@Slf4j
@Primary
@Component
@RequiredArgsConstructor
public class CompositeDocumentConversionEngine implements DocumentConversionEngine {

    private static final Set<String> IMAGE_EXTENSIONS = Set.of(".jpg", ".jpeg", ".png");

    private final ImageFormatConversionEngine imageFormatConversionEngine;
    private final EmbeddedImageDocxEngine embeddedImageDocxEngine;
    private final LibreOfficeConversionEngine libreOfficeConversionEngine;

    @Override
    public boolean supports(String sourceExtension, String targetFormat) {
        return imageFormatConversionEngine.supports(sourceExtension, targetFormat)
                || embeddedImageDocxEngine.supports(sourceExtension, targetFormat)
                || libreOfficeConversionEngine.supports(sourceExtension, targetFormat);
    }

    @Override
    public Path convert(Path sourceFile, Path jobOutputDirectory, String targetFormat) throws IOException, InterruptedException {
        String ext = sourceExtension(sourceFile);
        if (imageFormatConversionEngine.supports(ext, targetFormat)) {
            try {
                return imageFormatConversionEngine.convert(sourceFile, jobOutputDirectory, targetFormat);
            } catch (ConversionEngineException ex) {
                if (libreOfficeConversionEngine.supports(ext, targetFormat)) {
                    log.warn("ImageIO indisponible, repli LibreOffice: {}", ex.getMessage());
                    return libreOfficeConversionEngine.convert(sourceFile, jobOutputDirectory, targetFormat);
                }
                throw ex;
            }
        }
        if (isImageToDocx(ext, targetFormat)) {
            return embeddedImageDocxEngine.convert(sourceFile, jobOutputDirectory, targetFormat);
        }
        if (libreOfficeConversionEngine.supports(ext, targetFormat)) {
            return libreOfficeConversionEngine.convert(sourceFile, jobOutputDirectory, targetFormat);
        }
        throw new ConversionEngineException("Conversion non supportée pour cette combinaison source / cible.");
    }

    private static boolean isImageToDocx(String sourceExtension, String targetFormat) {
        if (targetFormat == null) {
            return false;
        }
        return IMAGE_EXTENSIONS.contains(sourceExtension) && "DOCX".equals(targetFormat.trim().toUpperCase(Locale.ROOT));
    }

    private static String sourceExtension(Path sourceFile) {
        String name = sourceFile.getFileName().toString();
        int i = name.lastIndexOf('.');
        return i >= 0 ? name.substring(i).toLowerCase(Locale.ROOT) : "";
    }
}
