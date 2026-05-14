package com.qualiged.conversion.application.port;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Outbound port: pluggable conversion engine (LibreOffice today, other engines later).
 */
public interface DocumentConversionEngine {

    /**
     * @param sourceExtension lower-case extension including dot, e.g. {@code .docx}
     * @param targetFormat    upper-case logical format, e.g. {@code PDF}
     */
    boolean supports(String sourceExtension, String targetFormat);

    /**
     * Converts {@code sourceFile} to {@code targetFormat} and writes result into {@code jobOutputDirectory}.
     *
     * @param targetFormat normalized upper-case format (e.g. {@code PDF}, {@code DOCX}, {@code XLSX})
     * @return absolute path to the produced file
     */
    Path convert(Path sourceFile, Path jobOutputDirectory, String targetFormat) throws IOException, InterruptedException;
}
