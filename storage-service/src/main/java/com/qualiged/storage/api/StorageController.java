package com.qualiged.storage.api;

import com.qualiged.storage.config.MinioProperties;
import com.qualiged.storage.dto.FileInfoResponse;
import com.qualiged.storage.dto.FileListResponse;
import com.qualiged.storage.dto.FileUploadResponse;
import com.qualiged.storage.dto.FileUrlResponse;
import com.qualiged.storage.dto.StorageStatsResponse;
import com.qualiged.storage.service.MinioService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import jakarta.servlet.http.HttpServletRequest;
import java.io.InputStream;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/storage")
@RequiredArgsConstructor
public class StorageController {

    private final MinioService minioService;
    private final MinioProperties minioProperties;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FileUploadResponse> upload(@RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(minioService.uploadFile(file));
    }

    @GetMapping("/stats")
    public ResponseEntity<StorageStatsResponse> stats() {
        return ResponseEntity.ok(minioService.getStats());
    }

    @GetMapping("/files")
    public ResponseEntity<FileListResponse> listFiles() {
        List<FileInfoResponse> files = minioService.listFiles();
        return ResponseEntity.ok(FileListResponse.builder()
                .bucket(minioProperties.getBucketName())
                .count(files.size())
                .files(files)
                .build());
    }

    /** Clé complète (ex. documents/uuid_fichier.pdf) — paramètre key ou chemin après /download/ */
    @GetMapping({"/download", "/download/**"})
    public ResponseEntity<InputStreamResource> download(
            @RequestParam(value = "key", required = false) String key,
            HttpServletRequest request) {
        String objectName = StringUtils.hasText(key) ? key : extractObjectKeyFromDownloadPath(request);
        InputStream stream = minioService.downloadFile(objectName);
        String contentType = minioService.resolveContentType(objectName);
        String filename = resolveDownloadFilename(objectName);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition(filename))
                .contentType(MediaType.parseMediaType(contentType))
                .body(new InputStreamResource(stream));
    }

    @GetMapping("/url/{objectName}")
    public ResponseEntity<FileUrlResponse> getUrl(@PathVariable String objectName) {
        return ResponseEntity.ok(minioService.getFileUrl(objectName));
    }

    @DeleteMapping({"/file", "/{objectName}"})
    public ResponseEntity<Void> delete(
            @RequestParam(value = "key", required = false) String key,
            @PathVariable(value = "objectName", required = false) String objectName) {
        String resolved = StringUtils.hasText(key) ? key : objectName;
        if (!StringUtils.hasText(resolved)) {
            throw new IllegalArgumentException("Le paramètre key est obligatoire");
        }
        minioService.deleteFile(resolved);
        return ResponseEntity.noContent().build();
    }

    private static String extractObjectKeyFromDownloadPath(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String marker = "/storage/download/";
        int idx = uri.indexOf(marker);
        if (idx < 0) {
            throw new IllegalArgumentException("Chemin de téléchargement invalide");
        }
        String raw = uri.substring(idx + marker.length());
        return URLDecoder.decode(raw, StandardCharsets.UTF_8);
    }

    private static String resolveDownloadFilename(String objectName) {
        if (!StringUtils.hasText(objectName)) {
            return "document";
        }
        int slash = objectName.lastIndexOf('/');
        String base = slash >= 0 ? objectName.substring(slash + 1) : objectName;
        int underscore = base.indexOf('_');
        if (underscore >= 0 && underscore < base.length() - 1) {
            return base.substring(underscore + 1);
        }
        return base;
    }

    private static String contentDisposition(String filename) {
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        return "attachment; filename=\"" + filename.replace("\"", "") + "\"; filename*=UTF-8''" + encoded;
    }
}
