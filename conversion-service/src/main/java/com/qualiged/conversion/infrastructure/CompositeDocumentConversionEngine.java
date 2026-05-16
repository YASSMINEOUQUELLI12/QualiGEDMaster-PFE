package com.qualiged.conversion.infrastructure;

import com.qualiged.conversion.application.port.DocumentConversionEngine;
import com.qualiged.conversion.exception.ConversionEngineException;
import com.qualiged.conversion.infrastructure.libreoffice.LibreOfficeConversionEngine;
import com.qualiged.conversion.infrastructure.ocr.RemoteOcrImageToDocxEngine;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Chaîne de moteurs : OCR image→DOCX via microservice ocr-service, puis LibreOffice (dont image→PDF).
 */
@Primary
@Component
@RequiredArgsConstructor
public class CompositeDocumentConversionEngine implements DocumentConversionEngine {

    private final RemoteOcrImageToDocxEngine remoteOcrImageToDocxEngine;
    private final LibreOfficeConversionEngine libreOfficeConversionEngine;

    @Override
    public boolean supports(String sourceExtension, String targetFormat) {
        return remoteOcrImageToDocxEngine.supports(sourceExtension, targetFormat)
                || libreOfficeConversionEngine.supports(sourceExtension, targetFormat);
    }

    @Override
    public Path convert(Path sourceFile, Path jobOutputDirectory, String targetFormat) throws IOException, InterruptedException {
        if (remoteOcrImageToDocxEngine.supports(sourceExtension(sourceFile), targetFormat)) {
            return remoteOcrImageToDocxEngine.convert(sourceFile, jobOutputDirectory, targetFormat);
        }
        if (libreOfficeConversionEngine.supports(sourceExtension(sourceFile), targetFormat)) {
            return libreOfficeConversionEngine.convert(sourceFile, jobOutputDirectory, targetFormat);
        }
        throw new ConversionEngineException("Conversion non supportée pour cette combinaison source / cible.");
    }

    private static String sourceExtension(Path sourceFile) {
        String name = sourceFile.getFileName().toString();
        int i = name.lastIndexOf('.');
        return i >= 0 ? name.substring(i).toLowerCase(Locale.ROOT) : "";
    }
}
