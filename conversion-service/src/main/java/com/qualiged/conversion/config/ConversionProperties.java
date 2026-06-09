package com.qualiged.conversion.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.ArrayList;
import java.util.List;

/**
 * Centralised conversion settings (YAML: {@code conversion.*}).
 */
@Getter
@Setter
@Validated
@ConfigurationProperties(prefix = "conversion")
public class ConversionProperties {

    /**
     * Directory where converted files are written (sub-folders per job).
     */
    private String outputDirectory = "./conversion-output";

    /**
     * LibreOffice / OpenOffice executable (e.g. {@code /usr/bin/soffice} or Windows path).
     */
    private String libreofficePath = "soffice";

    /**
     * Base URL du microservice OCR (image→DOCX via Tesseract), ex. {@code http://ocr-service:8087}.
     */
    private String ocrServiceBaseUrl = "http://localhost:8087";

    /**
     * Max wait for a single conversion subprocess.
     */
    private int processTimeoutSeconds = 120;

    /**
     * Répertoire de profil LO partagé (évite la recréation du profil utilisateur à chaque invocation).
     */
    private String libreofficeProfileDirectory = "/tmp/lo-conversion-profile";

    /**
     * Garde un processus {@code soffice --accept=socket…} actif pour réutiliser l'instance (beaucoup plus rapide en Docker).
     */
    private boolean libreofficeListenerEnabled = true;

    private int libreofficeListenerPort = 8100;

    /**
     * Délai après démarrage du listener avant d'accepter des conversions (initialisation LO).
     */
    private int libreofficeListenerWarmupSeconds = 4;

    /**
     * If non-empty, {@code sourcePath} must resolve under one of these roots (canonical paths).
     * Empty = no restriction (development only).
     */
    private List<String> allowedSourceRoots = new ArrayList<>();
}
