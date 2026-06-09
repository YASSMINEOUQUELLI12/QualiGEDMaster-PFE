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
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * File conversion via LibreOffice headless (scalable batch-friendly engine).
 */
@Slf4j
@Component("libreOfficeDocumentConversionEngine")
@RequiredArgsConstructor
public class LibreOfficeConversionEngine implements DocumentConversionEngine {

    private final ConversionProperties properties;
    private final LibreOfficeRuntime libreOfficeRuntime;

    @Override
    public boolean supports(String sourceExtension, String targetFormat) {
        if (targetFormat == null || sourceExtension == null) {
            return false;
        }
        String source = sourceExtension.toLowerCase(Locale.ROOT);
        String target = targetFormat.trim().toUpperCase(Locale.ROOT);
        return switch (source) {
            case ".pdf" -> Set.of("DOC", "DOCX", "XLSX", "JPG", "JPEG", "PNG", "TXT").contains(target);
            case ".docx", ".doc" -> Set.of("PDF", "TXT", "HTML", "XLSX", "JPG", "JPEG", "PNG").contains(target);
            case ".xlsx", ".xls" -> Set.of("PDF", "CSV", "DOCX", "JPG", "JPEG", "PNG").contains(target);
            case ".jpg", ".jpeg", ".png" -> Set.of("PDF", "DOCX", "XLSX", "JPG", "JPEG", "PNG").contains(target);
            default -> false;
        };
    }

    @Override
    public Path convert(Path sourceFile, Path jobOutputDirectory, String targetFormat) throws IOException, InterruptedException {
        Files.createDirectories(jobOutputDirectory);
        String target = targetFormat.trim().toLowerCase(Locale.ROOT);
        String sourceExt = extensionOf(sourceFile.getFileName().toString());
        String baseName = fileNameWithoutExtension(sourceFile.getFileName().toString());

        if ("pdf".equals(sourceExt) && "xlsx".equals(target)) {
            convertPdfToXlsxViaOdt(sourceFile, jobOutputDirectory, baseName);
        } else if ("pdf".equals(sourceExt) && "txt".equals(target)) {
            convertPdfToTxtViaOdt(sourceFile, jobOutputDirectory, baseName);
        } else if ("pdf".equals(sourceExt) && ("jpg".equals(target) || "jpeg".equals(target) || "png".equals(target))) {
            convertPdfToImage(sourceFile, jobOutputDirectory, baseName, target);
        } else if (("docx".equals(sourceExt) || "doc".equals(sourceExt)) && "txt".equals(target)) {
            runSimpleConvert(sourceFile, jobOutputDirectory, List.of("--writer"), "txt:Text", "LibreOffice DOCX→TXT");
        } else if (("docx".equals(sourceExt) || "doc".equals(sourceExt)) && "html".equals(target)) {
            runSimpleConvert(sourceFile, jobOutputDirectory, List.of("--writer"), "html:HTML", "LibreOffice DOCX→HTML");
        } else if (("xlsx".equals(sourceExt) || "xls".equals(sourceExt)) && "csv".equals(target)) {
            runSimpleConvert(sourceFile, jobOutputDirectory, List.of("--calc"), "csv", "LibreOffice XLSX→CSV");
        } else if (("docx".equals(sourceExt) || "doc".equals(sourceExt)) && "xlsx".equals(target)) {
            convertDocxToXlsx(sourceFile, jobOutputDirectory, baseName);
        } else if (("xlsx".equals(sourceExt) || "xls".equals(sourceExt)) && "docx".equals(target)) {
            runSimpleConvert(sourceFile, jobOutputDirectory, List.of("--calc"), "docx:Office Open XML Text", "LibreOffice XLSX→DOCX");
        } else if (("docx".equals(sourceExt) || "doc".equals(sourceExt)) && ("jpg".equals(target) || "jpeg".equals(target) || "png".equals(target))) {
            convertOfficeToImage(sourceFile, jobOutputDirectory, baseName, target, List.of("--writer"), "pdf:writer_web_pdf_Export", "LibreOffice DOCX→");
        } else if (("xlsx".equals(sourceExt) || "xls".equals(sourceExt)) && ("jpg".equals(target) || "jpeg".equals(target) || "png".equals(target))) {
            convertOfficeToImage(sourceFile, jobOutputDirectory, baseName, target, List.of("--calc"), "pdf:calc_pdf_Export", "LibreOffice XLSX→");
        } else if (("jpg".equals(sourceExt) || "jpeg".equals(sourceExt) || "png".equals(sourceExt)) && "docx".equals(target)) {
            convertImageToDocxViaPdf(sourceFile, jobOutputDirectory, baseName);
        } else if (("jpg".equals(sourceExt) || "jpeg".equals(sourceExt) || "png".equals(sourceExt)) && "xlsx".equals(target)) {
            convertImageToXlsxViaPdf(sourceFile, jobOutputDirectory, baseName);
        } else if (("jpg".equals(sourceExt) || "jpeg".equals(sourceExt) || "png".equals(sourceExt))
                && ("jpg".equals(target) || "jpeg".equals(target) || "png".equals(target))) {
            String imageTarget = "jpeg".equals(target) ? "jpg" : target;
            runSimpleConvert(sourceFile, jobOutputDirectory, List.of("--draw"), imageTarget, "LibreOffice Image→" + imageTarget.toUpperCase(Locale.ROOT));
        } else {
            List<String> cmd = new ArrayList<>(libreOfficeRuntime.baseSofficePrefix());

            String convertToArg = resolveConvertToArg(sourceExt, target);
            if ("xlsx".equals(sourceExt) || "xls".equals(sourceExt)) {
                cmd.add("--calc");
            }
            if (("jpg".equals(sourceExt) || "jpeg".equals(sourceExt) || "png".equals(sourceExt)) && "pdf".equals(target)) {
                cmd.add("--draw");
            }
            if ("pdf".equals(sourceExt)) {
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

        String outputExt = "jpeg".equals(target) ? "jpg" : target;
        Path expected = jobOutputDirectory.resolve(baseName + "." + outputExt).normalize().toAbsolutePath();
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
    private void convertPdfToXlsxViaOdt(Path sourcePdf, Path jobOutputDirectory, String baseName)
            throws IOException, InterruptedException {

        Path outDir = jobOutputDirectory.toAbsolutePath().normalize();
        Path odtPath = outDir.resolve(baseName + ".odt");
        Path xlsxPath = outDir.resolve(baseName + ".xlsx");

        List<String> cmd1 = new ArrayList<>(libreOfficeRuntime.baseSofficePrefix());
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

        convertOdtToXlsxViaPlainTextBridge(odtPath, outDir, baseName);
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
    private void convertPdfToTxtViaOdt(Path sourcePdf, Path jobOutputDirectory, String baseName)
            throws IOException, InterruptedException {
        Path outDir = jobOutputDirectory.toAbsolutePath().normalize();
        Path odtPath = outDir.resolve(baseName + ".odt");
        Path txtPath = outDir.resolve(baseName + ".txt");

        List<String> cmd1 = new ArrayList<>(libreOfficeRuntime.baseSofficePrefix());
        cmd1.add("--infilter=writer_pdf_import");
        cmd1.add("--convert-to");
        cmd1.add("odt:writer8");
        cmd1.add("--outdir");
        cmd1.add(outDir.toString());
        cmd1.add(sourcePdf.toAbsolutePath().toString());
        runLibreOffice(cmd1, "LibreOffice PDF→ODT");

        if (!Files.isRegularFile(odtPath)) {
            throw new ConversionEngineException("PDF→ODT failed, missing: " + odtPath);
        }

        List<String> toTxt = new ArrayList<>(libreOfficeRuntime.baseSofficePrefix());
        toTxt.add("--writer");
        toTxt.add("--convert-to");
        toTxt.add("txt:Text");
        toTxt.add("--outdir");
        toTxt.add(outDir.toString());
        toTxt.add(odtPath.toString());
        runLibreOffice(toTxt, "LibreOffice ODT→TXT");

        if (!Files.isRegularFile(txtPath)) {
            throw new ConversionEngineException("PDF→TXT failed, missing: " + txtPath);
        }

        try {
            Files.deleteIfExists(odtPath);
        } catch (IOException ignored) {
            // best-effort
        }
    }

    private void convertPdfToImage(Path sourcePdf, Path jobOutputDirectory, String baseName, String target)
            throws IOException, InterruptedException {
        String imageTarget = "jpeg".equals(target) ? "jpg" : target;
        runSimpleConvert(sourcePdf, jobOutputDirectory, List.of("--draw"), imageTarget, "LibreOffice PDF→" + imageTarget.toUpperCase(Locale.ROOT));
    }

    /** DOCX → texte tabulaire → XLSX (Writer puis Calc). */
    private void convertDocxToXlsx(Path sourceDocx, Path jobOutputDirectory, String baseName)
            throws IOException, InterruptedException {
        Path outDir = jobOutputDirectory.toAbsolutePath().normalize();
        Path xlsxPath = outDir.resolve(baseName + ".xlsx");
        Path txtPath = outDir.resolve(baseName + ".txt");
        Path csvPath = outDir.resolve(baseName + ".csv");

        runSimpleConvert(sourceDocx, outDir, List.of("--writer"), "txt:Text", "LibreOffice DOCX→TXT");
        Path calcInput = Files.isRegularFile(txtPath) ? txtPath : null;
        if (calcInput == null) {
            runSimpleConvert(sourceDocx, outDir, List.of("--writer"), "csv:Text (encoded):UTF-8,44,34,UTF-8", "LibreOffice DOCX→CSV");
            calcInput = Files.isRegularFile(csvPath) ? csvPath : null;
        }
        if (calcInput == null) {
            throw new ConversionEngineException("DOCX→XLSX impossible (ni .txt ni .csv produits).");
        }
        runSimpleConvert(calcInput, outDir, List.of("--calc"), "xlsx:Calc MS Excel 2007 XML", "LibreOffice texte→XLSX");
        if (!Files.isRegularFile(xlsxPath)) {
            throw new ConversionEngineException("DOCX→XLSX failed, missing: " + xlsxPath);
        }
        try {
            Files.deleteIfExists(txtPath);
            Files.deleteIfExists(csvPath);
        } catch (IOException ignored) {
            // best-effort
        }
    }

    /** Image → PDF (Draw) → DOCX (Writer). */
    private void convertImageToDocxViaPdf(Path sourceImage, Path jobOutputDirectory, String baseName)
            throws IOException, InterruptedException {
        Path outDir = jobOutputDirectory.toAbsolutePath().normalize();
        Path pdfPath = outDir.resolve(baseName + ".pdf");
        runSimpleConvert(sourceImage, outDir, List.of("--draw"), "pdf", "LibreOffice Image→PDF");
        if (!Files.isRegularFile(pdfPath)) {
            throw new ConversionEngineException("Image→PDF failed, missing: " + pdfPath);
        }
        List<String> cmd = new ArrayList<>(libreOfficeRuntime.baseSofficePrefix());
        cmd.add("--infilter=writer_pdf_import");
        cmd.add("--convert-to");
        cmd.add("docx:Office Open XML Text");
        cmd.add("--outdir");
        cmd.add(outDir.toString());
        cmd.add(pdfPath.toString());
        runLibreOffice(cmd, "LibreOffice PDF→DOCX");
        try {
            Files.deleteIfExists(pdfPath);
        } catch (IOException ignored) {
            // best-effort
        }
    }

    /** Image → PDF (Draw) → XLSX (Writer/Calc). */
    private void convertImageToXlsxViaPdf(Path sourceImage, Path jobOutputDirectory, String baseName)
            throws IOException, InterruptedException {
        Path outDir = jobOutputDirectory.toAbsolutePath().normalize();
        Path pdfPath = outDir.resolve(baseName + ".pdf");
        runSimpleConvert(sourceImage, outDir, List.of("--draw"), "pdf", "LibreOffice Image→PDF");
        if (!Files.isRegularFile(pdfPath)) {
            throw new ConversionEngineException("Image→PDF failed, missing: " + pdfPath);
        }
        convertPdfToXlsxViaOdt(pdfPath, outDir, baseName);
        try {
            Files.deleteIfExists(pdfPath);
        } catch (IOException ignored) {
            // best-effort
        }
    }

    /** Office → PDF → image (Draw). */
    private void convertOfficeToImage(Path sourceFile, Path jobOutputDirectory, String baseName, String target,
                                      List<String> moduleFlags, String pdfExportFilter, String labelPrefix)
            throws IOException, InterruptedException {
        Path outDir = jobOutputDirectory.toAbsolutePath().normalize();
        Path pdfPath = outDir.resolve(baseName + ".pdf");
        runSimpleConvert(sourceFile, outDir, moduleFlags, pdfExportFilter, labelPrefix + "PDF");
        if (!Files.isRegularFile(pdfPath)) {
            throw new ConversionEngineException(labelPrefix + "PDF failed, missing: " + pdfPath);
        }
        convertPdfToImage(pdfPath, outDir, baseName, target);
        try {
            Files.deleteIfExists(pdfPath);
        } catch (IOException ignored) {
            // best-effort
        }
    }

    private void runSimpleConvert(Path sourceFile, Path jobOutputDirectory, List<String> moduleFlags, String convertTo, String label)
            throws IOException, InterruptedException {
        List<String> cmd = new ArrayList<>(libreOfficeRuntime.baseSofficePrefix());
        cmd.addAll(moduleFlags);
        cmd.add("--convert-to");
        cmd.add(convertTo);
        cmd.add("--outdir");
        cmd.add(jobOutputDirectory.toAbsolutePath().toString());
        cmd.add(sourceFile.toAbsolutePath().toString());
        runLibreOffice(cmd, label);
    }

    private void convertOdtToXlsxViaPlainTextBridge(Path odtPath, Path outDir, String baseName)
            throws IOException, InterruptedException {
        Path txtPath = outDir.resolve(baseName + ".txt");
        Path csvPath = outDir.resolve(baseName + ".csv");

        List<String> toTxt = new ArrayList<>(libreOfficeRuntime.baseSofficePrefix());
        toTxt.add("--writer");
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
            List<String> toCsv = new ArrayList<>(libreOfficeRuntime.baseSofficePrefix());
            toCsv.add("--writer");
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

        List<String> toXlsx = new ArrayList<>(libreOfficeRuntime.baseSofficePrefix());
        toXlsx.add("--calc");
        toXlsx.add("--convert-to");
        toXlsx.add("xlsx:Calc MS Excel 2007 XML");
        toXlsx.add("--outdir");
        toXlsx.add(outDir.toString());
        toXlsx.add(calcInput.toString());

        log.info("PDF→XLSX step 3 (texte/CSV→XLSX via Calc): input={}", calcInput);
        runLibreOffice(toXlsx, "LibreOffice Calc →XLSX");
    }

    private void runLibreOffice(List<String> command, String labelForLog) throws IOException, InterruptedException {
        libreOfficeRuntime.runExclusive(() -> {
            try {
                executeLibreOfficeProcess(command, labelForLog);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new ConversionEngineException(labelForLog + " interrompu", e);
            } catch (IOException e) {
                throw new ConversionEngineException(labelForLog + " I/O: " + e.getMessage(), e);
            }
        });
    }

    private void executeLibreOfficeProcess(List<String> command, String labelForLog)
            throws IOException, InterruptedException {
        long started = System.nanoTime();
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
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - started);
        if (exit != 0) {
            log.error("{} exit code {} ({} ms) — output: {}", labelForLog, exit, elapsedMs, truncate(output));
            throw new ConversionEngineException(labelForLog + " failed (exit " + exit + "): " + truncate(output));
        }
        if (!output.isEmpty()) {
            log.debug("{} stdout ({} ms): {}", labelForLog, elapsedMs, truncate(output));
        } else {
            log.info("{} terminé en {} ms", labelForLog, elapsedMs);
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
            case "doc", "docx", "txt", "html" -> "writer_pdf_import";
            default -> null;
        };
    }

    private static String pdfExportConvertTo(String targetLower) {
        return switch (targetLower) {
            case "doc" -> "doc:MS Word 97";
            case "docx" -> "docx:Office Open XML Text";
            case "jpg", "jpeg" -> "jpg";
            case "png" -> "png";
            case "txt" -> "txt:Text";
            default -> targetLower;
        };
    }

    /** Filtres d'export explicites (souvent plus rapides que le format générique). */
    private static String resolveConvertToArg(String sourceExt, String targetLower) {
        if ("docx".equals(sourceExt) && "pdf".equals(targetLower)) {
            return "pdf:writer_web_pdf_Export";
        }
        if (("xlsx".equals(sourceExt) || "xls".equals(sourceExt)) && "pdf".equals(targetLower)) {
            return "pdf:calc_pdf_Export";
        }
        if ("pdf".equals(sourceExt)) {
            return pdfExportConvertTo(targetLower);
        }
        if (("jpg".equals(sourceExt) || "jpeg".equals(sourceExt) || "png".equals(sourceExt)) && "pdf".equals(targetLower)) {
            return "pdf";
        }
        return targetLower;
    }

    /**
     * Conversion minimale au démarrage pour chauffer LibreOffice (évite le cold start sur la 1re requête utilisateur).
     */
    public void runWarmupConversion() {
        if (!libreOfficeRuntime.isListenerReady()) {
            log.debug("Skip LibreOffice warmup: listener not ready");
            return;
        }
        try {
            Path warmupDir = Files.createTempDirectory("lo-warmup-");
            Path source = warmupDir.resolve("warmup.txt");
            Files.writeString(source, "QualiGED warmup");
            convert(source, warmupDir, "PDF");
            Files.walk(warmupDir)
                    .sorted((a, b) -> b.compareTo(a))
                    .forEach(p -> {
                        try {
                            Files.deleteIfExists(p);
                        } catch (IOException ignored) {
                            // best-effort
                        }
                    });
            log.info("LibreOffice warmup conversion completed");
        } catch (Exception e) {
            log.warn("LibreOffice warmup failed (non-fatal): {}", e.getMessage());
        }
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
