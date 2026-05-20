package com.qualiged.metadata.controller;

import com.qualiged.metadata.dto.response.DynamicFormResponse;
import com.qualiged.metadata.service.DynamicFormService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/forms")
@RequiredArgsConstructor
@Tag(name = "Dynamic Form", description = "APIs for generating dynamic forms")
public class DynamicFormController {

    private final DynamicFormService dynamicFormService;

    @GetMapping("/content-type/{contentTypeName}")
    @Operation(summary = "Generate dynamic form for a content type")
    public ResponseEntity<DynamicFormResponse> generateForm(@PathVariable String contentTypeName) {
        return ResponseEntity.ok(dynamicFormService.generateForm(contentTypeName));
    }

    @GetMapping("/content-type/{contentTypeName}/with-aspects")
    @Operation(summary = "Generate dynamic form with aspect fields")
    public ResponseEntity<DynamicFormResponse> generateFormWithAspects(@PathVariable String contentTypeName) {
        return ResponseEntity.ok(dynamicFormService.generateFormWithAspects(contentTypeName));
    }
}
