package com.qualiged.metadata.controller;

import com.qualiged.metadata.dto.request.ContentTypeRequest;
import com.qualiged.metadata.dto.response.ContentTypeResponse;
import com.qualiged.metadata.dto.response.PageResponse;
import com.qualiged.metadata.service.ContentTypeService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/content-types")
@RequiredArgsConstructor
@Tag(name = "Content Type", description = "APIs for managing document content types")
public class ContentTypeController {

    private final ContentTypeService contentTypeService;

    @PostMapping
    @Operation(summary = "Create a new content type")
    public ResponseEntity<ContentTypeResponse> create(
            @Valid @RequestBody ContentTypeRequest request,
            @RequestHeader(value = "X-User-Id", defaultValue = "system") String userId) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(contentTypeService.create(request, userId));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get content type by ID")
    public ResponseEntity<ContentTypeResponse> findById(@PathVariable Long id) {
        return ResponseEntity.ok(contentTypeService.findById(id));
    }

    @GetMapping("/by-name/{technicalName}")
    @Operation(summary = "Get content type by technical name")
    public ResponseEntity<ContentTypeResponse> findByTechnicalName(@PathVariable String technicalName) {
        return ResponseEntity.ok(contentTypeService.findByTechnicalName(technicalName));
    }

    @GetMapping
    @Operation(summary = "Get all content types")
    public ResponseEntity<PageResponse<ContentTypeResponse>> findAll(Pageable pageable) {
        return ResponseEntity.ok(contentTypeService.findAll(pageable));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Update content type")
    public ResponseEntity<ContentTypeResponse> update(
            @PathVariable Long id,
            @Valid @RequestBody ContentTypeRequest request) {
        return ResponseEntity.ok(contentTypeService.update(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete content type")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        contentTypeService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
