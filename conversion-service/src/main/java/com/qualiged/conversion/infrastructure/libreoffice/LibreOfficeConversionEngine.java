package com.qualiged.conversion.infrastructure.libreoffice;

import com.qualiged.conversion.application.port.DocumentConversionEngine;
import com.qualiged.conversion.config.ConversionProperties;
import com.qualiged.conversion.exception.ConversionEngineException;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/**
 * DOCX → PDF via LibreOffice headless (scalable batch-friendly engine).
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class LibreOfficeConversionEngine implements DocumentConversionEngine {

    private final ConversionProperties properties;

    @Override
    public boolean supports(String sourceExtension, String targetFormat) {
        if (targetFormat == null || sourceExtension == null) {
            return false;
        }
        return ".docx".equals(sourceExtension.toLowerCase(Locale.ROOT))
                && "PDF".equalsIgnoreCase(targetFormat.trim());
    }

    @Override
    public Path convert(Path sourceFile, Path jobOutputDirectory) throws IOException, InterruptedException {
        Files.createDirectories(jobOutputDirectory);
        String soffice = properties.getLibreofficePath();
        List<String> cmd = new ArrayList<>();
        cmd.add(soffice);
        cmd.add("--headless");
        cmd.add("--nologo");
        cmd.add("--nofirststartwizard");
        cmd.add("--convert-to");
        cmd.add("pdf");
        cmd.add("--outdir");
        cmd.add(jobOutputDirectory.toAbsolutePath().toString());
        cmd.add(sourceFile.toAbsolutePath().toString());

        log.info("Starting LibreOffice conversion: source={}, outDir={}", sourceFile, jobOutputDirectory);

        ProcessBuilder pb = new ProcessBuilder(cmd);
        pb.redirectErrorStream(true);
        Process process = pb.start();

        boolean finished = process.waitFor(properties.getProcessTimeoutSeconds(), TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new ConversionEngineException("LibreOffice timeout after " + properties.getProcessTimeoutSeconds() + "s");
        }

        int exit = process.exitValue();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        if (exit != 0) {
            log.error("LibreOffice exit code {} — output: {}", exit, output);
            throw new ConversionEngineException("LibreOffice failed (exit " + exit + "): " + truncate(output));
        }
        if (!output.isEmpty()) {
            log.debug("LibreOffice stdout: {}", truncate(output));
        }

        String baseName = fileNameWithoutExtension(sourceFile.getFileName().toString());
        Path expected = jobOutputDirectory.resolve(baseName + ".pdf").normalize().toAbsolutePath();
        if (!Files.isRegularFile(expected)) {
            throw new ConversionEngineException("Expected output missing: " + expected);
        }
        log.info("Conversion finished: {}", expected);
        return expected;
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
