package com.qualiged.document.controller;

import com.qualiged.document.dto.DocumentCreateRequest;
import com.qualiged.document.dto.DocumentResponse;
import com.qualiged.document.dto.DocumentStatusUpdateRequest;
import com.qualiged.document.dto.DocumentUpdateRequest;
import com.qualiged.document.security.JwtUtil;
import com.qualiged.document.service.DocumentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.bind.annotation.RequestPart;

import java.util.List;

@RestController
@RequestMapping("/documents")
@RequiredArgsConstructor
public class DocumentController {

    private final DocumentService documentService;
    private final JwtUtil jwtUtil;

    @PostMapping
    public ResponseEntity<DocumentResponse> createDocument(
            @RequestHeader("Authorization") String authorization,
            @Valid @RequestBody DocumentCreateRequest request) {
        Long userId = extractUserIdFromBearer(authorization);
        return ResponseEntity.ok(documentService.createDocument(userId, request));
    }

    @GetMapping
    public ResponseEntity<List<DocumentResponse>> getDocuments(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String type) {
        Long userId = extractUserIdFromBearer(authorization);
        return ResponseEntity.ok(documentService.getDocuments(userId, title, type));
    }

    @GetMapping("/{id}")
    public ResponseEntity<DocumentResponse> getDocument(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id) {
        Long userId = extractUserIdFromBearer(authorization);
        return ResponseEntity.ok(documentService.getDocument(userId, id));
    }

    @PutMapping("/{id}")
    public ResponseEntity<DocumentResponse> updateDocument(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id,
            @Valid @RequestBody DocumentUpdateRequest request) {
        Long userId = extractUserIdFromBearer(authorization);
        return ResponseEntity.ok(documentService.updateDocument(userId, id, request));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDocument(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id) {
        Long userId = extractUserIdFromBearer(authorization);
        documentService.deleteDocument(userId, id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/upload")
    public ResponseEntity<DocumentResponse> upload(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id,
            @RequestPart("file") MultipartFile file) {
        Long userId = extractUserIdFromBearer(authorization);
        return ResponseEntity.ok(documentService.uploadDocument(userId, id, file));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id) {
        Long userId = extractUserIdFromBearer(authorization);
        Resource resource = documentService.downloadCurrentDocument(userId, id);
        String fileName = resource.getFilename() != null ? resource.getFilename() : "document";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + fileName + "\"")
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .body(resource);
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<DocumentResponse> changeStatus(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id,
            @Valid @RequestBody DocumentStatusUpdateRequest request) {
        Long userId = extractUserIdFromBearer(authorization);
        return ResponseEntity.ok(documentService.changeStatus(userId, id, request));
    }

    private Long extractUserIdFromBearer(String authorization) {
        String token = authorization.replace("Bearer ", "").trim();
        return jwtUtil.extractUserId(token);
    }
}
