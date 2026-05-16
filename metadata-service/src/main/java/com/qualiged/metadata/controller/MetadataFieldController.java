package com.qualiged.metadata.controller;

import com.qualiged.metadata.dto.request.MetadataFieldRequest;
import com.qualiged.metadata.dto.response.MetadataFieldResponse;
import com.qualiged.metadata.service.MetadataFieldService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/fields")
@RequiredArgsConstructor
@Tag(name = "Metadata Field", description = "APIs for managing metadata fields")
public class MetadataFieldController {

    private final MetadataFieldService metadataFieldService;

    @PostMapping
    @Operation(summary = "Create a new metadata field")
    public ResponseEntity<MetadataFieldResponse> create(@Valid @RequestBody MetadataFieldRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(metadataFieldService.create(request));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get metadata field by ID")
    public ResponseEntity<MetadataFieldResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(metadataFieldService.findById(id));
    }

    @GetMapping("/by-content-type/{contentTypeName}")
    @Operation(summary = "Get fields by content type name")
    public ResponseEntity<List<MetadataFieldResponse>> findByContentTypeName(@PathVariable String contentTypeName) {
        return ResponseEntity.ok(metadataFieldService.findByContentTypeTechnicalName(contentTypeName));
    }

    @GetMapping("/by-content-type-id/{contentTypeId}")
    @Operation(summary = "Get fields by content type ID")
    public ResponseEntity<List<MetadataFieldResponse>> findByContentTypeId(@PathVariable Long contentTypeId) {
        return ResponseEntity.ok(metadataFieldService.findByContentTypeId(contentTypeId));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update metadata field")
    public ResponseEntity<MetadataFieldResponse> update(@PathVariable Long id, @Valid @RequestBody MetadataFieldRequest request) {
        return ResponseEntity.ok(metadataFieldService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete metadata field")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        metadataFieldService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
