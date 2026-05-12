package com.qualiged.conversion.application;

import com.qualiged.conversion.api.dto.ConvertDocumentRequest;
import com.qualiged.conversion.api.dto.ConvertDocumentResponse;
import com.qualiged.conversion.application.port.DocumentConversionEngine;
import com.qualiged.conversion.config.ConversionProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mockito;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

class DocumentConversionApplicationServiceTest {

    @Test
    void convert_returnsUnsupportedWhenExtensionNotDocx(@TempDir Path tmp) throws Exception {
        Path doc = tmp.resolve("a.txt");
        Files.writeString(doc, "x");

        DocumentConversionEngine engine = Mockito.mock(DocumentConversionEngine.class);
        Mockito.when(engine.supports(".txt", "PDF")).thenReturn(false);

        ConversionProperties props = new ConversionProperties();
        props.setOutputDirectory(tmp.resolve("out").toString());

        var svc = new DocumentConversionApplicationService(engine, props);
        var res = svc.convert(ConvertDocumentRequest.builder()
                .sourcePath(doc.toString())
                .targetFormat("PDF")
                .build());

        assertThat(res.isSuccess()).isFalse();
        assertThat(res.getErrorCode()).isEqualTo("UNSUPPORTED_CONVERSION");
    }
}
