package com.qualiged.metadata.controller;

import com.qualiged.metadata.dto.request.DocumentMetadataRequest;
import com.qualiged.metadata.dto.response.DocumentMetadataResponse;
import com.qualiged.metadata.service.DocumentMetadataService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/documents")
@RequiredArgsConstructor
@Tag(name = "Document Metadata", description = "APIs for managing document metadata values")
public class DocumentMetadataController {

    private final DocumentMetadataService documentMetadataService;

    @PostMapping("/metadata")
    @Operation(summary = "Save document metadata")
    public ResponseEntity<DocumentMetadataResponse> saveMetadata(
            @RequestBody DocumentMetadataRequest request,
            @RequestHeader(value = "X-User-Id", defaultValue = "system") String userId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(documentMetadataService.saveMetadata(request, userId));
    }

    @GetMapping("/{documentId}/metadata")
    @Operation(summary = "Get document metadata by document ID")
    public ResponseEntity<DocumentMetadataResponse> getMetadata(@PathVariable String documentId) {
        return ResponseEntity.ok(documentMetadataService.getMetadata(documentId));
    }

    @PutMapping("/{documentId}/metadata")
    @Operation(summary = "Update document metadata")
    public ResponseEntity<DocumentMetadataResponse> updateMetadata(
            @PathVariable String documentId,
            @RequestBody DocumentMetadataRequest request,
            @RequestHeader(value = "X-User-Id", defaultValue = "system") String userId) {
        request.setDocumentId(documentId);
        return ResponseEntity.ok(documentMetadataService.saveMetadata(request, userId));
    }

    @GetMapping("/{documentId}/metadata/{fieldName}/history")
    @Operation(summary = "Get metadata history for a field")
    public ResponseEntity<List<DocumentMetadataResponse.MetadataValueResponse>> getHistory(
            @PathVariable String documentId,
            @PathVariable String fieldName) {
        return ResponseEntity.ok(documentMetadataService.getMetadataHistory(documentId, fieldName));
    }

    @DeleteMapping("/{documentId}/metadata")
    @Operation(summary = "Delete all metadata for a document")
    public ResponseEntity<Void> deleteMetadata(@PathVariable String documentId) {
        documentMetadataService.deleteByDocumentId(documentId);
        return ResponseEntity.noContent().build();
    }
}
