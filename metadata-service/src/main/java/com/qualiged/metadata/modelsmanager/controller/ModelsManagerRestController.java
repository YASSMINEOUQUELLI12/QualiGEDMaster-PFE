package com.qualiged.metadata.modelsmanager.controller;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.qualiged.metadata.dto.response.PageResponse;
import com.qualiged.metadata.modelsmanager.domain.MmModelStatus;
import com.qualiged.metadata.modelsmanager.domain.MmPropertyOwnerType;
import com.qualiged.metadata.modelsmanager.dto.*;
import com.qualiged.metadata.modelsmanager.service.ModelsManagerService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Models Manager REST API (QualiGED / Alfresco Admin Tools parity — fully dynamic catalogue).
 *
 * Base path aligns with modular gateway routing: {@code /api/v1/models-manager}.
 */
@RestController
@RequestMapping("/api/v1/models-manager")
@RequiredArgsConstructor
@Tag(name = "Models Manager")
public class ModelsManagerRestController {

    private final ModelsManagerService modelsManagerService;
    private final ObjectMapper objectMapper;

    // --- Models ---

    @GetMapping("/models")
    public ResponseEntity<PageResponse<MmModelResponse>> models(
            @RequestParam(required = false) String query, Pageable pageable) {
        return ResponseEntity.ok(modelsManagerService.listModels(query, pageable));
    }

    @PostMapping("/models")
    public ResponseEntity<MmModelResponse> createModel(@Valid @RequestBody MmModelRequest request) {
        return ResponseEntity.ok(modelsManagerService.createModel(request));
    }

    @GetMapping("/models/{modelId}")
    public ResponseEntity<MmModelResponse> getModel(@PathVariable Long modelId) {
        return ResponseEntity.ok(modelsManagerService.getModel(modelId));
    }

    @PutMapping("/models/{modelId}")
    public ResponseEntity<MmModelResponse> updateModel(@PathVariable Long modelId, @Valid @RequestBody MmModelRequest rq) {
        return ResponseEntity.ok(modelsManagerService.updateModel(modelId, rq));
    }

    @DeleteMapping("/models/{modelId}")
    public ResponseEntity<Void> deleteModel(@PathVariable Long modelId) {
        modelsManagerService.deleteModel(modelId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/models/{modelId}/active")
    public ResponseEntity<MmModelResponse> activateModel(
            @PathVariable Long modelId, @RequestParam boolean active) {
        return ResponseEntity.ok(modelsManagerService.setModelActive(modelId, active));
    }

    @PatchMapping("/models/{modelId}/status")
    public ResponseEntity<MmModelResponse> statusModel(@PathVariable Long modelId,
                                                       @RequestParam MmModelStatus status) {
        return ResponseEntity.ok(modelsManagerService.setModelStatus(modelId, status));
    }

    @GetMapping(value = "/models/{modelId}/export", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> export(@PathVariable Long modelId) throws Exception {
        return ResponseEntity.ok(modelsManagerService.exportModel(modelId));
    }

    @PostMapping(value = "/models/import", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<MmModelResponse> importModel(@RequestBody JsonNode payload) throws Exception {
        return ResponseEntity.ok(modelsManagerService.importModelJson(objectMapper.writeValueAsString(payload)));
    }

    @GetMapping("/models/{modelId}/model-versions")
    public ResponseEntity<PageResponse<MmModelVersionResponse>> modelVersions(
            @PathVariable Long modelId, Pageable pageable) {
        return ResponseEntity.ok(modelsManagerService.modelVersions(modelId, pageable));
    }

    // --- Document types ---

    @GetMapping("/models/{modelId}/types")
    public ResponseEntity<PageResponse<MmDocumentTypeResponse>> types(
            @PathVariable Long modelId, @RequestParam(required = false) String query, Pageable pageable) {
        return ResponseEntity.ok(modelsManagerService.listTypes(modelId, query, pageable));
    }

    @PostMapping("/models/{modelId}/types")
    public ResponseEntity<MmDocumentTypeResponse> createType(
            @PathVariable Long modelId, @Valid @RequestBody MmDocumentTypeRequest rq) {
        return ResponseEntity.ok(modelsManagerService.createType(modelId, rq));
    }

    @GetMapping("/types/{typeId}")
    public ResponseEntity<MmDocumentTypeResponse> getType(@PathVariable Long typeId) {
        return ResponseEntity.ok(modelsManagerService.getType(typeId));
    }

    @PutMapping("/types/{typeId}")
    public ResponseEntity<MmDocumentTypeResponse> updateType(
            @PathVariable Long typeId, @Valid @RequestBody MmDocumentTypeRequest rq) {
        return ResponseEntity.ok(modelsManagerService.updateType(typeId, rq));
    }

    @DeleteMapping("/types/{typeId}")
    public ResponseEntity<Void> deleteType(@PathVariable Long typeId) {
        modelsManagerService.deleteType(typeId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping(value = "/types/{typeId}/dynamic-form", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<JsonNode> dynamicForm(@PathVariable Long typeId) {
        return ResponseEntity.ok(modelsManagerService.dynamicForm(typeId));
    }

    // --- Aspects ---

    @GetMapping("/models/{modelId}/aspects")
    public ResponseEntity<PageResponse<MmAspectResponse>> aspects(
            @PathVariable Long modelId, @RequestParam(required = false) String query, Pageable pageable) {
        return ResponseEntity.ok(modelsManagerService.listAspects(modelId, query, pageable));
    }

    @PostMapping("/models/{modelId}/aspects")
    public ResponseEntity<MmAspectResponse> createAspect(@PathVariable Long modelId, @Valid @RequestBody MmAspectRequest rq) {
        return ResponseEntity.ok(modelsManagerService.createAspect(modelId, rq));
    }

    @GetMapping("/aspects/{aspectId}")
    public ResponseEntity<MmAspectResponse> getAspect(@PathVariable Long aspectId) {
        return ResponseEntity.ok(modelsManagerService.getAspect(aspectId));
    }

    @PutMapping("/aspects/{aspectId}")
    public ResponseEntity<MmAspectResponse> updateAspect(@PathVariable Long aspectId, @Valid @RequestBody MmAspectRequest rq) {
        return ResponseEntity.ok(modelsManagerService.updateAspect(aspectId, rq));
    }

    @DeleteMapping("/aspects/{aspectId}")
    public ResponseEntity<Void> deleteAspect(@PathVariable Long aspectId) {
        modelsManagerService.deleteAspect(aspectId);
        return ResponseEntity.noContent().build();
    }

    // --- Properties ---

    @GetMapping("/properties")
    public ResponseEntity<PageResponse<MmPropertyResponse>> propertiesPage(
            @RequestParam MmPropertyOwnerType ownerType,
            @RequestParam Long ownerId,
            @RequestParam(required = false) String query,
            Pageable pageable) {
        return ResponseEntity.ok(modelsManagerService.listProperties(ownerType, ownerId, query, pageable));
    }

    @PostMapping("/properties")
    public ResponseEntity<MmPropertyResponse> createProp(@Valid @RequestBody MmPropertyRequest rq) {
        return ResponseEntity.ok(modelsManagerService.createProperty(rq));
    }

    @GetMapping("/properties/{propertyId}")
    public ResponseEntity<MmPropertyResponse> getProp(@PathVariable Long propertyId) {
        return ResponseEntity.ok(modelsManagerService.getProperty(propertyId));
    }

    @PutMapping("/properties/{propertyId}")
    public ResponseEntity<MmPropertyResponse> updateProp(@PathVariable Long propertyId, @Valid @RequestBody MmPropertyRequest rq) {
        return ResponseEntity.ok(modelsManagerService.updateProperty(propertyId, rq));
    }

    @DeleteMapping("/properties/{propertyId}")
    public ResponseEntity<Void> deleteProp(@PathVariable Long propertyId) {
        modelsManagerService.deleteProperty(propertyId);
        return ResponseEntity.noContent().build();
    }

    // --- Constraints ---

    @GetMapping("/properties/{propertyId}/constraints")
    public ResponseEntity<List<MmConstraintResponse>> constraints(@PathVariable Long propertyId) {
        return ResponseEntity.ok(modelsManagerService.listConstraints(propertyId));
    }

    @PostMapping("/constraints")
    public ResponseEntity<MmConstraintResponse> createConstraint(@Valid @RequestBody MmConstraintRequest rq) {
        return ResponseEntity.ok(modelsManagerService.createConstraint(rq));
    }

    @DeleteMapping("/constraints/{constraintId}")
    public ResponseEntity<Void> deleteConstraint(@PathVariable Long constraintId) {
        modelsManagerService.deleteConstraint(constraintId);
        return ResponseEntity.noContent().build();
    }

    // --- Forms ---

    @GetMapping("/types/{typeId}/forms")
    public ResponseEntity<MmFormResponse> getForm(@PathVariable Long typeId) {
        return ResponseEntity.ok(modelsManagerService.getFormByType(typeId));
    }

    @PutMapping("/forms")
    public ResponseEntity<MmFormResponse> upsertForm(@Valid @RequestBody MmFormRequest rq) {
        return ResponseEntity.ok(modelsManagerService.upsertForm(rq));
    }

    @DeleteMapping("/forms/{formId}")
    public ResponseEntity<Void> deleteForm(@PathVariable Long formId) {
        modelsManagerService.deleteForm(formId);
        return ResponseEntity.noContent().build();
    }

    // --- Associations ---

    @GetMapping("/types/{sourceTypeId}/associations")
    public ResponseEntity<PageResponse<MmAssociationResponse>> assocs(@PathVariable Long sourceTypeId, Pageable pageable) {
        return ResponseEntity.ok(modelsManagerService.listAssociationsForSource(sourceTypeId, pageable));
    }

    @PostMapping("/associations")
    public ResponseEntity<MmAssociationResponse> createAssoc(@Valid @RequestBody MmAssociationRequest rq) {
        return ResponseEntity.ok(modelsManagerService.createAssociation(rq));
    }

    @DeleteMapping("/associations/{associationId}")
    public ResponseEntity<Void> deleteAssoc(@PathVariable Long associationId) {
        modelsManagerService.deleteAssociation(associationId);
        return ResponseEntity.noContent().build();
    }

    // --- Mandatory aspects ---

    @GetMapping("/types/{typeId}/mandatory-aspects")
    public ResponseEntity<List<MmMandatoryAspectResponse>> mand(@PathVariable Long typeId) {
        return ResponseEntity.ok(modelsManagerService.listMandatory(typeId));
    }

    @PostMapping("/mandatory-aspects")
    public ResponseEntity<MmMandatoryAspectResponse> addMand(@Valid @RequestBody MmMandatoryAspectRequest rq) {
        return ResponseEntity.ok(modelsManagerService.addMandatoryAspect(rq));
    }

    @DeleteMapping("/types/{typeId}/mandatory-aspects/{aspectId}")
    public ResponseEntity<Void> remMand(@PathVariable Long typeId, @PathVariable Long aspectId) {
        modelsManagerService.removeMandatoryAspect(typeId, aspectId);
        return ResponseEntity.noContent().build();
    }

    // --- Search ---

    @GetMapping("/search/fields")
    @Operation(summary = "Returns searchable Properties for dynamic SOLR/elasticsearch adapters")
    public ResponseEntity<List<MmPropertyResponse>> searchFields(@RequestParam(required = false) String q) {
        return ResponseEntity.ok(modelsManagerService.searchableFieldCatalog(q));
    }
}
