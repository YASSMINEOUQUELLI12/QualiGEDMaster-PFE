package com.qualiged.conversion.infrastructure.image;

import com.qualiged.conversion.application.port.DocumentConversionEngine;
import com.qualiged.conversion.exception.ConversionEngineException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * Crée un DOCX valide avec l'image intégrée (sans LibreOffice ni OCR).
 */
@Slf4j
@Component
public class EmbeddedImageDocxEngine implements DocumentConversionEngine {

    private static final Set<String> IMAGE_SOURCES = Set.of(".jpg", ".jpeg", ".png");
    private static final long EMU_PER_INCH = 914_400L;
    private static final long MAX_WIDTH_EMU = EMU_PER_INCH * 6;

    @Override
    public boolean supports(String sourceExtension, String targetFormat) {
        if (sourceExtension == null || targetFormat == null) {
            return false;
        }
        String source = sourceExtension.toLowerCase(Locale.ROOT);
        String target = targetFormat.trim().toUpperCase(Locale.ROOT);
        return IMAGE_SOURCES.contains(source) && "DOCX".equals(target);
    }

    @Override
    public Path convert(Path sourceFile, Path jobOutputDirectory, String targetFormat) throws IOException {
        Files.createDirectories(jobOutputDirectory);
        String baseName = fileNameWithoutExtension(sourceFile.getFileName().toString());
        Path docxPath = jobOutputDirectory.resolve(baseName + ".docx").normalize().toAbsolutePath();

        String sourceExt = extensionOf(sourceFile.getFileName().toString());
        byte[] imageBytes = Files.readAllBytes(sourceFile);
        ImageDimensions dimensions = readDimensions(sourceFile, imageBytes);

        String mediaFileName = mediaFileName(sourceExt);
        long widthEmu = dimensions.widthEmu();
        long heightEmu = dimensions.heightEmu();

        byte[] docxBytes = buildDocx(imageBytes, mediaFileName, widthEmu, heightEmu);
        Files.write(docxPath, docxBytes);
        log.info("Image→DOCX (image intégrée) terminé: {}, bytes={}", docxPath, docxBytes.length);
        return docxPath;
    }

    private static ImageDimensions readDimensions(Path sourceFile, byte[] imageBytes) throws IOException {
        BufferedImage image;
        try (InputStream in = Files.newInputStream(sourceFile)) {
            image = ImageIO.read(in);
        }
        if (image == null) {
            throw new ConversionEngineException("Impossible de lire l'image source: " + sourceFile);
        }
        int pxWidth = Math.max(1, image.getWidth());
        int pxHeight = Math.max(1, image.getHeight());
        long widthEmu = MAX_WIDTH_EMU;
        long heightEmu = Math.max(1, (widthEmu * pxHeight) / pxWidth);
        return new ImageDimensions(widthEmu, heightEmu);
    }

    private static byte[] buildDocx(byte[] imageBytes, String mediaFileName, long widthEmu, long heightEmu) throws IOException {
        String documentXml = documentXml(widthEmu, heightEmu);
        String contentTypesXml = contentTypesXml(mediaFileName);
        String rootRelsXml = """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/>
                </Relationships>
                """;
        String documentRelsXml = """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
                  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/image" Target="media/%s"/>
                </Relationships>
                """.formatted(mediaFileName);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            writeEntry(zip, "[Content_Types].xml", contentTypesXml.getBytes(StandardCharsets.UTF_8));
            writeEntry(zip, "_rels/.rels", rootRelsXml.getBytes(StandardCharsets.UTF_8));
            writeEntry(zip, "word/document.xml", documentXml.getBytes(StandardCharsets.UTF_8));
            writeEntry(zip, "word/_rels/document.xml.rels", documentRelsXml.getBytes(StandardCharsets.UTF_8));
            writeEntry(zip, "word/media/" + mediaFileName, imageBytes);
        }
        return out.toByteArray();
    }

    private static void writeEntry(ZipOutputStream zip, String name, byte[] data) throws IOException {
        ZipEntry entry = new ZipEntry(name);
        zip.putNextEntry(entry);
        zip.write(data);
        zip.closeEntry();
    }

    private static String contentTypesXml(String mediaFileName) {
        String imageDefault = mediaFileName.endsWith(".png")
                ? "<Default Extension=\"png\" ContentType=\"image/png\"/>"
                : "<Default Extension=\"jpeg\" ContentType=\"image/jpeg\"/>";
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
                  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
                  <Default Extension="xml" ContentType="application/xml"/>
                  %s
                  <Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>
                </Types>
                """.formatted(imageDefault);
    }

    private static String documentXml(long widthEmu, long heightEmu) {
        return """
                <?xml version="1.0" encoding="UTF-8" standalone="yes"?>
                <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"
                            xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"
                            xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing"
                            xmlns:a="http://schemas.openxmlformats.org/drawingml/2006/main"
                            xmlns:pic="http://schemas.openxmlformats.org/drawingml/2006/picture">
                  <w:body>
                    <w:p>
                      <w:r>
                        <w:drawing>
                          <wp:inline distT="0" distB="0" distL="0" distR="0">
                            <wp:extent cx="%d" cy="%d"/>
                            <wp:docPr id="1" name="Image"/>
                            <a:graphic>
                              <a:graphicData uri="http://schemas.openxmlformats.org/drawingml/2006/picture">
                                <pic:pic>
                                  <pic:nvPicPr>
                                    <pic:cNvPr id="0" name="Image"/>
                                    <pic:cNvPicPr/>
                                  </pic:nvPicPr>
                                  <pic:blipFill>
                                    <a:blip r:embed="rId1"/>
                                    <a:stretch><a:fillRect/></a:stretch>
                                  </pic:blipFill>
                                  <pic:spPr>
                                    <a:xfrm>
                                      <a:off x="0" y="0"/>
                                      <a:ext cx="%d" cy="%d"/>
                                    </a:xfrm>
                                    <a:prstGeom prst="rect"><a:avLst/></a:prstGeom>
                                  </pic:spPr>
                                </pic:pic>
                              </a:graphicData>
                            </a:graphic>
                          </wp:inline>
                        </w:drawing>
                      </w:r>
                    </w:p>
                    <w:sectPr>
                      <w:pgSz w:w="11906" w:h="16838"/>
                      <w:pgMar w:top="1440" w:right="1440" w:bottom="1440" w:left="1440"/>
                    </w:sectPr>
                  </w:body>
                </w:document>
                """.formatted(widthEmu, heightEmu, widthEmu, heightEmu);
    }

    private static String mediaFileName(String sourceExt) {
        return switch (sourceExt) {
            case "png" -> "image1.png";
            case "jpg", "jpeg" -> "image1.jpeg";
            default -> "image1.bin";
        };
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

    private record ImageDimensions(long widthEmu, long heightEmu) {
    }
}
