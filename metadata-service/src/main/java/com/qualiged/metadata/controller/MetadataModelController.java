package com.qualiged.metadata.controller;

import com.qualiged.metadata.dto.request.MetadataModelRequest;
import com.qualiged.metadata.dto.response.MetadataModelResponse;
import com.qualiged.metadata.dto.response.PageResponse;
import com.qualiged.metadata.service.MetadataModelService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/models")
@RequiredArgsConstructor
@Tag(name = "Metadata Model", description = "APIs for managing metadata models")
public class MetadataModelController {

    private final MetadataModelService metadataModelService;

    @PostMapping
    @Operation(summary = "Create a new metadata model")
    public ResponseEntity<MetadataModelResponse> create(
            @Valid @RequestBody MetadataModelRequest request,
            @RequestHeader(value = "X-User-Id", defaultValue = "system") String userId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(metadataModelService.create(request, userId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get metadata model by ID")
    public ResponseEntity<MetadataModelResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(metadataModelService.findById(id));
    }

    @GetMapping("/by-name/{technicalName}")
    @Operation(summary = "Get metadata model by technical name")
    public ResponseEntity<MetadataModelResponse> findByTechnicalName(@PathVariable String technicalName) {
        return ResponseEntity.ok(metadataModelService.findByTechnicalName(technicalName));
    }

    @GetMapping
    @Operation(summary = "Get all metadata models")
    public ResponseEntity<PageResponse<MetadataModelResponse>> findAll(Pageable pageable) {
        return ResponseEntity.ok(metadataModelService.findAll(pageable));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update metadata model")
    public ResponseEntity<MetadataModelResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody MetadataModelRequest request) {
        return ResponseEntity.ok(metadataModelService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete metadata model")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        metadataModelService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
