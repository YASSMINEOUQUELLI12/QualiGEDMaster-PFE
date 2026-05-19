package com.qualiged.storage.api;

import com.qualiged.storage.config.MinioProperties;
import com.qualiged.storage.dto.FileInfoResponse;
import com.qualiged.storage.dto.FileListResponse;
import com.qualiged.storage.dto.FileUploadResponse;
import com.qualiged.storage.dto.FileUrlResponse;
import com.qualiged.storage.service.MinioService;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.InputStreamResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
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

    @GetMapping("/files")
    public ResponseEntity<FileListResponse> listFiles() {
        List<FileInfoResponse> files = minioService.listFiles();
        return ResponseEntity.ok(FileListResponse.builder()
                .bucket(minioProperties.getBucketName())
                .count(files.size())
                .files(files)
                .build());
    }

    @GetMapping("/download/{objectName}")
    public ResponseEntity<InputStreamResource> download(@PathVariable String objectName) {
        InputStream stream = minioService.downloadFile(objectName);
        String contentType = minioService.resolveContentType(objectName);
        String filename = objectName.contains("_")
                ? objectName.substring(objectName.indexOf('_') + 1)
                : objectName;
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition(filename))
                .contentType(MediaType.parseMediaType(contentType))
                .body(new InputStreamResource(stream));
    }

    @GetMapping("/url/{objectName}")
    public ResponseEntity<FileUrlResponse> getUrl(@PathVariable String objectName) {
        return ResponseEntity.ok(minioService.getFileUrl(objectName));
    }

    @DeleteMapping("/{objectName}")
    public ResponseEntity<Void> delete(@PathVariable String objectName) {
        minioService.deleteFile(objectName);
        return ResponseEntity.noContent().build();
    }

    private static String contentDisposition(String filename) {
        String encoded = URLEncoder.encode(filename, StandardCharsets.UTF_8).replace("+", "%20");
        return "attachment; filename=\"" + filename.replace("\"", "") + "\"; filename*=UTF-8''" + encoded;
    }
}
