package com.qualiged.conversion.api;

import com.qualiged.conversion.api.dto.ConvertDocumentRequest;
import com.qualiged.conversion.api.dto.ConvertDocumentResponse;
import com.qualiged.conversion.application.DocumentConversionApplicationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@RestController
@RequestMapping("/conversions")
@RequiredArgsConstructor
public class ConversionController {

    private final DocumentConversionApplicationService conversionApplicationService;

    /**
     * Converts a document on the local filesystem (shared volume in Docker / NFS in production).
     */
    @PostMapping("/convert")
    public ResponseEntity<ConvertDocumentResponse> convert(@Valid @RequestBody ConvertDocumentRequest request) {
        log.info("Conversion request: sourcePath={}, targetFormat={}", request.getSourcePath(), request.getTargetFormat());
        ConvertDocumentResponse body = conversionApplicationService.convert(request);
        if (body.isSuccess()) {
            return ResponseEntity.ok(body);
        }
        String code = body.getErrorCode() != null ? body.getErrorCode() : "UNKNOWN";
        return switch (code) {
            case "SOURCE_NOT_FOUND", "PATH_NOT_ALLOWED", "SOURCE_PATH_ERROR" -> ResponseEntity.badRequest().body(body);
            case "UNSUPPORTED_CONVERSION" -> ResponseEntity.status(422).body(body);
            default -> ResponseEntity.internalServerError().body(body);
        };
    }

    /**
     * Upload a DOCX from the GED UI and receive the converted PDF (binary).
     */
    @PostMapping(value = "/convert-upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> convertUpload(@RequestParam("file") MultipartFile file) {
        log.info("convert-upload: name={}, size={}, contentType={}",
                file.getOriginalFilename(), file.getSize(), file.getContentType());
        byte[] pdf = conversionApplicationService.convertUploadedDocxToPdf(file);
        String downloadName = suggestPdfDownloadName(file.getOriginalFilename());
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + downloadName + "\"")
                .body(pdf);
    }

    private static String suggestPdfDownloadName(String original) {
        if (original == null || original.isBlank()) {
            return "document.pdf";
        }
        String base = original.replaceAll("(?i)\\.docx$", "");
        if (!base.toLowerCase().endsWith(".pdf")) {
            return base + ".pdf";
        }
        return base;
    }
}
