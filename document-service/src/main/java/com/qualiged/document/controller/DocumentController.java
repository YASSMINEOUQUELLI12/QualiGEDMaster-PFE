package com.qualiged.document.controller;

import com.qualiged.document.dto.DocumentCreateRequest;
import com.qualiged.document.dto.DocumentResponse;
import com.qualiged.document.dto.DocumentSearchResponse;
import com.qualiged.document.dto.DocumentStatusUpdateRequest;
import com.qualiged.document.dto.DocumentUpdateRequest;
import com.qualiged.document.entity.DocumentStatus;
import com.qualiged.document.security.JwtUtil;
import com.qualiged.document.service.DocumentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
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
import java.time.LocalDate;

@Slf4j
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
    public ResponseEntity<DocumentSearchResponse> getDocuments(
            @RequestHeader("Authorization") String authorization,
            @RequestParam(required = false) String title,
            @RequestParam(required = false) String type,
            @RequestParam(required = false) String author,
            @RequestParam(required = false) DocumentStatus status,
            @RequestParam(required = false) LocalDate fromDate,
            @RequestParam(required = false) LocalDate toDate,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "false") boolean archived,
            @RequestParam(defaultValue = "false") boolean deleted,
            @RequestParam(required = false) String sort,
            @RequestParam(required = false) String direction) {
        Long userId = extractUserIdFromBearer(authorization);
        String role = extractRoleFromBearer(authorization);
        return ResponseEntity.ok(documentService.getDocuments(userId, role, title, type, author, status, fromDate, toDate, page, size, archived, deleted, sort, direction));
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
        String role = extractRoleFromBearer(authorization);
        documentService.deleteDocument(userId, role, id);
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

    @PostMapping("/upload")
    public ResponseEntity<DocumentResponse> uploadNewDocument(
            @RequestHeader("Authorization") String authorization,
            @RequestPart("file") MultipartFile file,
            @RequestPart("title") String title,
            @RequestPart("type") String type,
            @RequestPart("author") String author) {
        Long userId = extractUserIdFromBearer(authorization);
        return ResponseEntity.ok(documentService.uploadNewDocument(userId, file, title, type, author));
    }

    /**
     * Enregistre le résultat d'une conversion comme nouvelle version du document source (MinIO + historique).
     */
    @PostMapping("/{id}/register-converted")
    public ResponseEntity<DocumentResponse> registerConvertedDocument(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id,
            @RequestPart("file") MultipartFile file,
            @RequestPart("targetFormat") String targetFormat) {
        Long userId = extractUserIdFromBearer(authorization);
        log.info("[Conversion] POST /documents/{}/register-converted — userId={}, file={}, size={}, target={}",
                id, userId, file.getOriginalFilename(), file.getSize(), targetFormat);
        return ResponseEntity.ok(documentService.registerConvertedDocument(userId, id, file, targetFormat));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id) {
        Long userId = extractUserIdFromBearer(authorization);
        Resource resource = documentService.downloadCurrentDocument(userId, id);
        String fileName = resource.getFilename() != null ? resource.getFilename() : "document";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDispositionInline(fileName))
                .contentType(resolveMediaTypeFromFileName(fileName))
                .body(resource);
    }

    @GetMapping("/{id}/versions/{versionId}/download")
    public ResponseEntity<Resource> downloadVersion(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id,
            @PathVariable Long versionId) {
        Long userId = extractUserIdFromBearer(authorization);
        Resource resource = documentService.downloadVersion(userId, id, versionId);
        String fileName = resource.getFilename() != null ? resource.getFilename() : "version";
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, contentDispositionInline(fileName))
                .contentType(resolveMediaTypeFromFileName(fileName))
                .body(resource);
    }

    @PatchMapping("/{id}/versions/{versionId}/restore-current")
    public ResponseEntity<DocumentResponse> restoreVersionAsCurrent(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id,
            @PathVariable Long versionId) {
        Long userId = extractUserIdFromBearer(authorization);
        return ResponseEntity.ok(documentService.restoreVersionAsCurrent(userId, id, versionId));
    }

    private static MediaType resolveMediaTypeFromFileName(String fileName) {
        if (fileName == null) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".pdf")) {
            return MediaType.APPLICATION_PDF;
        }
        if (lower.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return MediaType.IMAGE_JPEG;
        }
        if (lower.endsWith(".gif")) {
            return MediaType.IMAGE_GIF;
        }
        if (lower.endsWith(".webp")) {
            return MediaType.parseMediaType("image/webp");
        }
        if (lower.endsWith(".docx")) {
            return MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.wordprocessingml.document");
        }
        if (lower.endsWith(".doc")) {
            return MediaType.parseMediaType("application/msword");
        }
        if (lower.endsWith(".xlsx")) {
            return MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        }
        if (lower.endsWith(".xls")) {
            return MediaType.parseMediaType("application/vnd.ms-excel");
        }
        return MediaType.APPLICATION_OCTET_STREAM;
    }

    private static String contentDispositionInline(String fileName) {
        return "inline; filename=\"" + fileName.replace("\"", "") + "\"";
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<DocumentResponse> changeStatus(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id,
            @Valid @RequestBody DocumentStatusUpdateRequest request) {
        Long userId = extractUserIdFromBearer(authorization);
        return ResponseEntity.ok(documentService.changeStatus(userId, id, request));
    }

    @PatchMapping("/{id}/archive")
    public ResponseEntity<DocumentResponse> archiveDocument(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id) {
        Long userId = extractUserIdFromBearer(authorization);
        return ResponseEntity.ok(documentService.archiveDocument(userId, id));
    }

    @PatchMapping("/{id}/restore")
    public ResponseEntity<DocumentResponse> restoreDocument(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id) {
        Long userId = extractUserIdFromBearer(authorization);
        return ResponseEntity.ok(documentService.restoreDocument(userId, id));
    }

    @DeleteMapping("/{id}/hard")
    public ResponseEntity<Void> hardDeleteDocument(
            @RequestHeader("Authorization") String authorization,
            @PathVariable Long id) {
        Long userId = extractUserIdFromBearer(authorization);
        documentService.hardDeleteDocument(userId, id);
        return ResponseEntity.noContent().build();
    }

    private Long extractUserIdFromBearer(String authorization) {
        String token = authorization.replace("Bearer ", "").trim();
        return jwtUtil.extractUserId(token);
    }

    private String extractRoleFromBearer(String authorization) {
        String token = authorization.replace("Bearer ", "").trim();
        return jwtUtil.extractRole(token);
    }
}
