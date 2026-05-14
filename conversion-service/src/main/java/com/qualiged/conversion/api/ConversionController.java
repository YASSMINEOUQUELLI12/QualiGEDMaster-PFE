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
     * Upload a file from GED and receive converted file as binary attachment.
     */
    @PostMapping(value = "/convert-upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<byte[]> convertUpload(
            @RequestParam("file") MultipartFile file,
            @RequestParam(value = "targetFormat", defaultValue = "PDF") String targetFormat
    ) {
        log.info("convert-upload: name={}, size={}, contentType={}, target={}",
                file.getOriginalFilename(), file.getSize(), file.getContentType(), targetFormat);
        var result = conversionApplicationService.convertUploadedFile(file, targetFormat);
        return ResponseEntity.ok()
                .contentType(mediaTypeFor(result.outputExtension()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + result.outputFileName() + "\"")
                .body(result.bytes());
    }

    private static MediaType mediaTypeFor(String extension) {
        return switch ((extension == null ? "" : extension).toLowerCase()) {
            case "pdf" -> MediaType.APPLICATION_PDF;
            case "doc" -> MediaType.parseMediaType("application/msword");
            case "docx" -> MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document");
            case "xlsx" -> MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            default -> MediaType.APPLICATION_OCTET_STREAM;
        };
    }
}
