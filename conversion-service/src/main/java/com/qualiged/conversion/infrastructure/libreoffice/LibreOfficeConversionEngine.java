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
 * File conversion via LibreOffice headless (scalable batch-friendly engine).
 */
@Slf4j
@Component("libreOfficeDocumentConversionEngine")
@RequiredArgsConstructor
public class LibreOfficeConversionEngine implements DocumentConversionEngine {

    private final ConversionProperties properties;

    @Override
    public boolean supports(String sourceExtension, String targetFormat) {
        if (targetFormat == null || sourceExtension == null) {
            return false;
        }
        String source = sourceExtension.toLowerCase(Locale.ROOT);
        String target = targetFormat.trim().toUpperCase(Locale.ROOT);
        if (".docx".equals(source) && "PDF".equals(target)) {
            return true;
        }
        if (".pdf".equals(source) && ("DOC".equals(target) || "DOCX".equals(target) || "XLSX".equals(target))) {
            return true;
        }
        if ((".jpg".equals(source) || ".jpeg".equals(source) || ".png".equals(source)) && "PDF".equals(target)) {
            return true;
        }
        if ((".xlsx".equals(source) || ".xls".equals(source)) && ("PDF".equals(target) || "DOCX".equals(target))) {
            return true;
        }
        return false;
    }

    @Override
    public Path convert(Path sourceFile, Path jobOutputDirectory, String targetFormat) throws IOException, InterruptedException {
        Files.createDirectories(jobOutputDirectory);
        String soffice = properties.getLibreofficePath();
        String target = targetFormat.trim().toLowerCase(Locale.ROOT);
        String sourceExt = extensionOf(sourceFile.getFileName().toString());
        String baseName = fileNameWithoutExtension(sourceFile.getFileName().toString());

        if ("pdf".equals(sourceExt) && "xlsx".equals(target)) {
            convertPdfToXlsxViaOdt(soffice, sourceFile, jobOutputDirectory, baseName);
        } else {
            List<String> cmd = new ArrayList<>();
            cmd.add(soffice);
            cmd.add("--headless");
            cmd.add("--nologo");
            cmd.add("--nofirststartwizard");

            String convertToArg = target;
            if ("xlsx".equals(sourceExt) || "xls".equals(sourceExt)) {
                cmd.add("--calc");
                if ("docx".equals(target)) {
                    convertToArg = "docx";
                } else if ("pdf".equals(target)) {
                    convertToArg = "pdf";
                }
            }
            if ("pdf".equals(sourceExt)) {
                // Without --infilter, PDF opens in Draw (draw_pdf_import); Draw has no DOC/DOCX export.
                String pdfInfilter = pdfImportInfilter(target);
                if (pdfInfilter != null) {
                    cmd.add("--infilter=" + pdfInfilter);
                }
                convertToArg = pdfExportConvertTo(target);
            }

            cmd.add("--convert-to");
            cmd.add(convertToArg);
            cmd.add("--outdir");
            cmd.add(jobOutputDirectory.toAbsolutePath().toString());
            cmd.add(sourceFile.toAbsolutePath().toString());

            log.info("Starting LibreOffice conversion: source={}, outDir={}", sourceFile, jobOutputDirectory);
            runLibreOffice(cmd, "LibreOffice");
        }

        Path expected = jobOutputDirectory.resolve(baseName + "." + target).normalize().toAbsolutePath();
        if (!Files.isRegularFile(expected)) {
            throw new ConversionEngineException("Expected output missing: " + expected);
        }
        log.info("Conversion finished: {}", expected);
        return expected;
    }

    /**
     * PDF→ODT (Writer + {@code writer_pdf_import}), puis texte tabulaire → XLSX (Calc).
     * Writer n’expose pas en CLI de filtre d’export {@code csv} / {@code xlsx} fiable pour un ODT ; le filtre
     * {@code txt:Text} (API « Text ») produit un fichier que Calc importe puis exporte en XLSX.
     */
    private void convertPdfToXlsxViaOdt(String soffice, Path sourcePdf, Path jobOutputDirectory, String baseName)
            throws IOException, InterruptedException {

        Path outDir = jobOutputDirectory.toAbsolutePath().normalize();
        Path odtPath = outDir.resolve(baseName + ".odt");
        Path xlsxPath = outDir.resolve(baseName + ".xlsx");

        List<String> cmd1 = new ArrayList<>();
        cmd1.add(soffice);
        cmd1.add("--headless");
        cmd1.add("--nologo");
        cmd1.add("--nofirststartwizard");
        cmd1.add("--infilter=writer_pdf_import");
        cmd1.add("--convert-to");
        cmd1.add("odt:writer8");
        cmd1.add("--outdir");
        cmd1.add(outDir.toString());
        cmd1.add(sourcePdf.toAbsolutePath().toString());

        log.info("PDF→XLSX step 1 (PDF→ODT): source={}, outDir={}", sourcePdf, outDir);
        runLibreOffice(cmd1, "LibreOffice PDF→ODT");
        if (!Files.isRegularFile(odtPath)) {
            throw new ConversionEngineException("PDF→ODT failed, missing: " + odtPath);
        }

        convertOdtToXlsxViaPlainTextBridge(soffice, odtPath, outDir, baseName);
        if (!Files.isRegularFile(xlsxPath)) {
            throw new ConversionEngineException("PDF→XLSX failed (ODT→TXT→XLSX), missing: " + xlsxPath);
        }

        try {
            Files.deleteIfExists(odtPath);
            Files.deleteIfExists(outDir.resolve(baseName + ".csv"));
            Files.deleteIfExists(outDir.resolve(baseName + ".txt"));
        } catch (IOException ignored) {
            // best-effort
        }
    }

    /**
     * ODT → fichier texte (Writer, filtre « Text »), puis → XLSX (Calc). Si {@code txt:Text} échoue, essai
     * {@code csv:Text (encoded):…} (UTF-8, séparateur virgule).
     */
    private void convertOdtToXlsxViaPlainTextBridge(String soffice, Path odtPath, Path outDir, String baseName)
            throws IOException, InterruptedException {
        Path txtPath = outDir.resolve(baseName + ".txt");
        Path csvPath = outDir.resolve(baseName + ".csv");

        List<String> toTxt = new ArrayList<>();
        toTxt.add(soffice);
        toTxt.add("--writer");
        toTxt.add("--headless");
        toTxt.add("--nologo");
        toTxt.add("--nofirststartwizard");
        toTxt.add("--convert-to");
        toTxt.add("txt:Text");
        toTxt.add("--outdir");
        toTxt.add(outDir.toString());
        toTxt.add(odtPath.toString());

        log.info("PDF→XLSX step 2 (ODT→TXT via Writer): odt={}", odtPath);
        try {
            runLibreOffice(toTxt, "LibreOffice Writer ODT→TXT");
        } catch (ConversionEngineException ex) {
            log.warn("Writer ODT→TXT failed: {}", ex.getMessage());
        }

        Path calcInput = Files.isRegularFile(txtPath) ? txtPath : null;
        if (calcInput == null) {
            List<String> toCsv = new ArrayList<>();
            toCsv.add(soffice);
            toCsv.add("--writer");
            toCsv.add("--headless");
            toCsv.add("--nologo");
            toCsv.add("--nofirststartwizard");
            toCsv.add("--convert-to");
            toCsv.add("csv:Text (encoded):UTF-8,44,34,UTF-8");
            toCsv.add("--outdir");
            toCsv.add(outDir.toString());
            toCsv.add(odtPath.toString());
            log.info("PDF→XLSX step 2b (ODT→CSV via Writer, filtre Text encoded): odt={}", odtPath);
            runLibreOffice(toCsv, "LibreOffice Writer ODT→CSV");
            calcInput = Files.isRegularFile(csvPath) ? csvPath : null;
        }

        if (calcInput == null) {
            throw new ConversionEngineException(
                    "ODT→fichier tabulaire impossible (ni .txt ni .csv produits). Vérifiez LibreOffice Writer dans l’image.");
        }

        List<String> toXlsx = new ArrayList<>();
        toXlsx.add(soffice);
        toXlsx.add("--calc");
        toXlsx.add("--headless");
        toXlsx.add("--nologo");
        toXlsx.add("--nofirststartwizard");
        toXlsx.add("--convert-to");
        toXlsx.add("xlsx:Calc MS Excel 2007 XML");
        toXlsx.add("--outdir");
        toXlsx.add(outDir.toString());
        toXlsx.add(calcInput.toString());

        log.info("PDF→XLSX step 3 (texte/CSV→XLSX via Calc): input={}", calcInput);
        runLibreOffice(toXlsx, "LibreOffice Calc →XLSX");
    }

    private void runLibreOffice(List<String> command, String labelForLog) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(true);
        Process process = pb.start();

        boolean finished = process.waitFor(properties.getProcessTimeoutSeconds(), TimeUnit.SECONDS);
        if (!finished) {
            process.destroyForcibly();
            throw new ConversionEngineException(labelForLog + " timeout after " + properties.getProcessTimeoutSeconds() + "s");
        }

        int exit = process.exitValue();
        String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
        if (exit != 0) {
            log.error("{} exit code {} — output: {}", labelForLog, exit, truncate(output));
            throw new ConversionEngineException(labelForLog + " failed (exit " + exit + "): " + truncate(output));
        }
        if (!output.isEmpty()) {
            log.debug("{} stdout: {}", labelForLog, truncate(output));
        }
        if (looksLikeLibreOfficeConversionFailure(output)) {
            throw new ConversionEngineException(labelForLog + ": " + truncate(output));
        }
    }

    private static String fileNameWithoutExtension(String name) {
        int i = name.lastIndexOf('.');
        return i > 0 ? name.substring(0, i) : name;
    }

    private static String extensionOf(String fileName) {
        int i = fileName.lastIndexOf('.');
        if (i <= 0 || i == fileName.length() - 1) {
            return "";
        }
        return fileName.substring(i + 1).toLowerCase(Locale.ROOT);
    }

    /**
     * PDF import filter so the document opens in the right module (see LibreOffice help "Filters for PDFIMPORT").
     * {@code writer_pdf_import} avoids Draw, which cannot export DOC/DOCX.
     */
    private static String pdfImportInfilter(String targetLower) {
        return switch (targetLower) {
            case "doc", "docx" -> "writer_pdf_import";
            default -> null;
        };
    }

    private static String pdfExportConvertTo(String targetLower) {
        return switch (targetLower) {
            case "doc" -> "doc:MS Word 97";
            case "docx" -> "docx:Office Open XML Text";
            default -> targetLower;
        };
    }

    private static boolean looksLikeLibreOfficeConversionFailure(String output) {
        if (output == null || output.isEmpty()) {
            return false;
        }
        String o = output.toLowerCase(Locale.ROOT);
        return o.contains("error: no export filter")
                || o.contains("error: source file could not be loaded")
                || o.contains("error: please verify input parameters")
                || o.contains("unspecified application error");
    }

    private static String truncate(String s) {
        if (s == null) {
            return "";
        }
        return s.length() > 2000 ? s.substring(0, 2000) + "…" : s;
    }
}
