package com.qualiged.metadata.modelsmanager.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qualiged.metadata.dto.response.PageResponse;
import com.qualiged.metadata.exception.DuplicateResourceException;
import com.qualiged.metadata.exception.ResourceNotFoundException;
import com.qualiged.metadata.modelsmanager.domain.MmConstraintType;
import com.qualiged.metadata.modelsmanager.domain.MmModelStatus;
import com.qualiged.metadata.modelsmanager.domain.MmPropertyOwnerType;
import com.qualiged.metadata.modelsmanager.dto.*;
import com.qualiged.metadata.modelsmanager.dynamicform.ModelsManagerDynamicFormComposer;
import com.qualiged.metadata.modelsmanager.entity.*;
import com.qualiged.metadata.modelsmanager.kafka.ModelsManagerEventPublisher;
import com.qualiged.metadata.modelsmanager.repository.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Orchestrates Models Manager catalogue (dynamic document models, Alfresco-parity behaviour).
 */
@Service
@Transactional
@RequiredArgsConstructor
public class ModelsManagerService {

    private final ObjectMapper objectMapper;
    private final MmModelRepository modelRepository;
    private final MmDocumentTypeRepository documentTypeRepository;
    private final MmAspectRepository aspectsRepository;
    private final MmPropertyRepository propertyRepository;
    private final MmConstraintRepository constraintRepository;
    private final MmFormRepository formRepository;
    private final MmAssociationRepository associationRepository;
    private final MmMandatoryAspectRepository mandatoryAspectRepository;
    private final MmModelVersionRepository modelVersionRepository;
    private final ModelsManagerDynamicFormComposer dynamicFormComposer;
    private final ModelsManagerEventPublisher eventPublisher;

    // --- Models ---

    @Transactional(readOnly = true)
    public PageResponse<MmModelResponse> listModels(String query, Pageable pageable) {
        Page<MmModelEntity> page =
                query == null || query.isBlank()
                        ? modelRepository.findAll(pageable)
                        : modelRepository.findByNameContainingIgnoreCaseOrCodeContainingIgnoreCase(
                                query, query, pageable);
        return PageResponse.of(page.map(this::toModelResponse));
    }

    @Transactional(readOnly = true)
    public MmModelResponse getModel(Long id) {
        return modelRepository.findById(id).map(this::toModelResponse)
                .orElseThrow(() -> new ResourceNotFoundException("MmModel", id));
    }

    public MmModelResponse createModel(@Valid MmModelRequest rq) {
        if (modelRepository.existsByCode(rq.getCode())) {
            throw new DuplicateResourceException("MmModel", rq.getCode());
        }
        MmModelEntity e = MmModelEntity.builder()
                .name(rq.getName())
                .code(rq.getCode())
                .namespace(rq.getNamespace())
                .description(rq.getDescription())
                .version(rq.getVersion() != null ? rq.getVersion() : "1.0")
                .status(rq.getStatus() != null ? rq.getStatus() : MmModelStatus.DRAFT)
                .active(rq.getActive() != null ? rq.getActive() : true)
                .build();
        MmModelEntity saved = modelRepository.save(e);
        notifyModel(saved.getId(), saved.getCode(), "CREATED");
        return toModelResponse(saved);
    }

    public MmModelResponse updateModel(Long id, @Valid MmModelRequest rq) {
        MmModelEntity e = loadModel(id);
        if (!e.getCode().equals(rq.getCode()) && modelRepository.existsByCode(rq.getCode())) {
            throw new DuplicateResourceException("MmModel", rq.getCode());
        }
        e.setName(rq.getName());
        e.setCode(rq.getCode());
        e.setNamespace(rq.getNamespace());
        e.setDescription(rq.getDescription());
        if (rq.getVersion() != null) e.setVersion(rq.getVersion());
        if (rq.getStatus() != null) e.setStatus(rq.getStatus());
        if (rq.getActive() != null) e.setActive(rq.getActive());
        MmModelEntity saved = modelRepository.save(e);
        notifyModel(saved.getId(), saved.getCode(), "UPDATED");
        return toModelResponse(saved);
    }

    public void deleteModel(Long id) {
        MmModelEntity e = loadModel(id);
        modelRepository.delete(e);
        notifyModel(id, e.getCode(), "DELETED");
    }

    public MmModelResponse setModelActive(Long id, boolean active) {
        MmModelEntity e = loadModel(id);
        e.setActive(active);
        MmModelEntity saved = modelRepository.save(e);
        notifyModel(id, saved.getCode(), active ? "ACTIVATED" : "DEACTIVATED");
        return toModelResponse(saved);
    }

    public MmModelResponse setModelStatus(Long id, MmModelStatus status) {
        MmModelEntity e = loadModel(id);
        e.setStatus(status);
        MmModelEntity saved = modelRepository.save(e);
        notifyModel(id, saved.getCode(), "STATUS_" + status);
        return toModelResponse(saved);
    }

    /** Serialises catalogue + persists {@link MmModelVersionEntity} snapshot */
    public String exportModel(Long modelId) throws Exception {
        MmModelEntity m = loadModel(modelId);
        ObjectNode root = objectMapper.createObjectNode();
        root.putPOJO("model", toModelResponse(m));

        ArrayNode types = objectMapper.createArrayNode();
        for (MmDocumentTypeEntity t : documentTypeRepository.findByModelIdOrderByCode(modelId)) {
            ObjectNode n = objectMapper.convertValue(toTypeResponse(t), ObjectNode.class);
            ArrayNode propArr = objectMapper.createArrayNode();
            for (MmPropertyEntity p :
                    propertyRepository.findByOwnerTypeAndOwnerIdOrderByDisplayOrderAsc(
                            MmPropertyOwnerType.DOCUMENT_TYPE, t.getId())) {
                propArr.add(objectMapper.convertValue(toPropResponsePlain(p), JsonNode.class));
            }
            n.set("properties", propArr);
            types.add(n);
        }
        root.set("documentTypes", types);

        ArrayNode aspects = objectMapper.createArrayNode();
        for (MmAspectEntity a : aspectsRepository.findByModelIdOrderByCode(modelId)) {
            ObjectNode n = objectMapper.convertValue(toAspectResponse(a), ObjectNode.class);
            ArrayNode propArr = objectMapper.createArrayNode();
            for (MmPropertyEntity p :
                    propertyRepository.findByOwnerTypeAndOwnerIdOrderByDisplayOrderAsc(
                            MmPropertyOwnerType.ASPECT, a.getId())) {
                propArr.add(objectMapper.convertValue(toPropResponsePlain(p), JsonNode.class));
            }
            n.set("properties", propArr);
            aspects.add(n);
        }
        root.set("aspects", aspects);

        String json = objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(root);
        modelVersionRepository.save(MmModelVersionEntity.builder()
                .modelId(modelId)
                .version(m.getVersion() + "+" + LocalDateTime.now())
                .exportedJson(json)
                .build());
        notifyModel(modelId, m.getCode(), "EXPORT");
        return json;
    }

    /** Minimal import scaffold: expects {@code exportModel} shaped JSON root with model subtree */
    public MmModelResponse importModelJson(String payload) throws Exception {
        JsonNode root = objectMapper.readTree(payload);
        JsonNode mn = root.get("model") != null ? root.get("model") : root;
        MmModelRequest rq = objectMapper.treeToValue(mn, MmModelRequest.class);
        if (rq != null && rq.getCode() != null && modelRepository.existsByCode(rq.getCode())) {
            throw new DuplicateResourceException("MmModel-import", rq.getCode());
        }
        return createModel(rq);
    }

    @Transactional(readOnly = true)
    public PageResponse<MmModelVersionResponse> modelVersions(Long modelId, Pageable pageable) {
        loadModel(modelId);
        return PageResponse.of(
                modelVersionRepository.findByModelIdOrderByCreatedAtDesc(modelId, pageable).map(v ->
                        MmModelVersionResponse.builder()
                                .id(v.getId())
                                .modelId(v.getModelId())
                                .version(v.getVersion())
                                .exportedJson(v.getExportedJson())
                                .createdAt(v.getCreatedAt())
                                .build()));
    }

    // --- Document types ---

    @Transactional(readOnly = true)
    public PageResponse<MmDocumentTypeResponse> listTypes(Long modelId, String query, Pageable pageable) {
        loadModel(modelId);
        Page<MmDocumentTypeEntity> page =
                query == null || query.isBlank()
                        ? documentTypeRepository.findByModelId(modelId, pageable)
                        : documentTypeRepository.search(modelId, query, pageable);
        return PageResponse.of(page.map(this::toTypeResponse));
    }

    public MmDocumentTypeResponse createType(Long modelId, @Valid MmDocumentTypeRequest rq) {
        loadModel(modelId);
        if (documentTypeRepository.existsByModelIdAndCode(modelId, rq.getCode())) {
            throw new DuplicateResourceException("MmDocumentType", rq.getCode());
        }
        if (rq.getParentTypeId() != null) {
            MmDocumentTypeEntity parent =
                    documentTypeRepository.findById(rq.getParentTypeId())
                            .orElseThrow(() -> new ResourceNotFoundException("MmDocumentType-parent", rq.getParentTypeId()));
            if (!parent.getModelId().equals(modelId)) {
                throw new IllegalArgumentException("Parent type belongs to another model");
            }
        }
        MmDocumentTypeEntity e = MmDocumentTypeEntity.builder()
                .modelId(modelId)
                .name(rq.getName())
                .code(rq.getCode())
                .parentTypeId(rq.getParentTypeId())
                .description(rq.getDescription())
                .creatable(booleanOr(rq.getCreatable(), true))
                .archiveable(booleanOr(rq.getArchiveable(), true))
                .versionable(booleanOr(rq.getVersionable(), true))
                .build();
        return toTypeResponse(documentTypeRepository.save(e));
    }

    @Transactional(readOnly = true)
    public MmDocumentTypeResponse getType(Long typeId) {
        return toTypeResponse(loadType(typeId));
    }

    public MmDocumentTypeResponse updateType(Long typeId, @Valid MmDocumentTypeRequest rq) {
        MmDocumentTypeEntity e = loadType(typeId);
        if (!e.getCode().equals(rq.getCode())) {
            if (documentTypeRepository.existsByModelIdAndCode(e.getModelId(), rq.getCode())) {
                throw new DuplicateResourceException("MmDocumentType", rq.getCode());
            }
        }
        e.setName(rq.getName());
        e.setCode(rq.getCode());
        e.setParentTypeId(rq.getParentTypeId());
        e.setDescription(rq.getDescription());
        if (rq.getCreatable() != null) e.setCreatable(rq.getCreatable());
        if (rq.getArchiveable() != null) e.setArchiveable(rq.getArchiveable());
        if (rq.getVersionable() != null) e.setVersionable(rq.getVersionable());
        return toTypeResponse(documentTypeRepository.save(e));
    }

    public void deleteType(Long typeId) {
        documentTypeRepository.delete(loadType(typeId));
    }

    /** Dynamic form envelope for Angular (type + tabs + fields) */
    @Transactional(readOnly = true)
    public JsonNode dynamicForm(Long typeId) {
        loadType(typeId);
        return dynamicFormComposer.compose(typeId);
    }

    // --- Aspects ---

    @Transactional(readOnly = true)
    public PageResponse<MmAspectResponse> listAspects(Long modelId, String query, Pageable pageable) {
        loadModel(modelId);
        Page<MmAspectEntity> page =
                query == null || query.isBlank()
                        ? aspectsRepository.findByModelId(modelId, pageable)
                        : aspectsRepository.search(modelId, query, pageable);
        return PageResponse.of(page.map(this::toAspectResponse));
    }

    public MmAspectResponse createAspect(Long modelId, @Valid MmAspectRequest rq) {
        loadModel(modelId);
        if (aspectsRepository.existsByModelIdAndCode(modelId, rq.getCode())) {
            throw new DuplicateResourceException("MmAspect", rq.getCode());
        }
        MmAspectEntity e = MmAspectEntity.builder()
                .modelId(modelId)
                .name(rq.getName())
                .code(rq.getCode())
                .description(rq.getDescription())
                .build();
        return toAspectResponse(aspectsRepository.save(e));
    }

    @Transactional(readOnly = true)
    public MmAspectResponse getAspect(Long id) {
        return toAspectResponse(loadAspect(id));
    }

    public MmAspectResponse updateAspect(Long id, @Valid MmAspectRequest rq) {
        MmAspectEntity e = loadAspect(id);
        if (!e.getCode().equals(rq.getCode()) && aspectsRepository.existsByModelIdAndCode(e.getModelId(), rq.getCode())) {
            throw new DuplicateResourceException("MmAspect", rq.getCode());
        }
        e.setName(rq.getName());
        e.setCode(rq.getCode());
        e.setDescription(rq.getDescription());
        return toAspectResponse(aspectsRepository.save(e));
    }

    public void deleteAspect(Long id) {
        aspectsRepository.delete(loadAspect(id));
    }

    // --- Properties ---

    @Transactional(readOnly = true)
    public PageResponse<MmPropertyResponse> listProperties(
            MmPropertyOwnerType ownerType, Long ownerId, String query, Pageable pageable) {
        Page<MmPropertyEntity> page =
                query == null || query.isBlank()
                        ? propertyRepository.findByOwnerTypeAndOwnerId(ownerType, ownerId, pageable)
                        : propertyRepository.search(ownerType, ownerId, query, pageable);
        return PageResponse.of(page.map(p -> toPropResponsePlain(p)));
    }

    public MmPropertyResponse createProperty(@Valid MmPropertyRequest rq) {
        if (propertyRepository.existsByOwnerTypeAndOwnerIdAndCode(rq.getOwnerType(), rq.getOwnerId(), rq.getCode())) {
            throw new DuplicateResourceException("MmProperty", rq.getCode());
        }
        MmPropertyEntity e = mapNewProperty(rq);
        return toPropResponsePlain(propertyRepository.save(e));
    }

    @Transactional(readOnly = true)
    public MmPropertyResponse getProperty(Long id) {
        return toPropResponsePlain(loadProperty(id));
    }

    public MmPropertyResponse updateProperty(Long id, @Valid MmPropertyRequest rq) {
        MmPropertyEntity e = loadProperty(id);
        entityOwnerGuard(e, rq);
        if (!(e.getCode().equals(rq.getCode()))
                && propertyRepository.existsByOwnerTypeAndOwnerIdAndCode(rq.getOwnerType(), rq.getOwnerId(), rq.getCode())) {
            throw new DuplicateResourceException("MmProperty", rq.getCode());
        }
        mergeProperty(e, rq);
        return toPropResponsePlain(propertyRepository.save(e));
    }

    public void deleteProperty(Long id) {
        propertyRepository.delete(loadProperty(id));
    }

    // --- Constraints ---

    @Transactional(readOnly = true)
    public List<MmConstraintResponse> listConstraints(Long propertyId) {
        loadProperty(propertyId);
        return constraintRepository.findByPropertyId(propertyId).stream()
                .map(this::toConstraintResponse)
                .collect(Collectors.toList());
    }

    public MmConstraintResponse createConstraint(@Valid MmConstraintRequest rq) {
        loadProperty(rq.getPropertyId());
        validateConstraint(rq);
        MmConstraintEntity e = MmConstraintEntity.builder()
                .propertyId(rq.getPropertyId())
                .constraintType(rq.getConstraintType())
                .valuesJson(rq.getValuesJson())
                .regexPattern(rq.getRegexPattern())
                .minValue(rq.getMinValue())
                .maxValue(rq.getMaxValue())
                .errorMessage(rq.getErrorMessage())
                .build();
        return toConstraintResponse(constraintRepository.save(e));
    }

    public void deleteConstraint(Long id) {
        constraintRepository.delete(
                constraintRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("MmConstraint", id)));
    }

    // --- Forms ---

    public MmFormResponse upsertForm(@Valid MmFormRequest rq) {
        validateJson(rq.getJsonConfig());
        loadType(rq.getTypeId());
        var existing = formRepository.findByTypeId(rq.getTypeId());
        if (existing.isPresent()) {
            MmFormEntity e = existing.get();
            e.setJsonConfig(rq.getJsonConfig());
            return toFormResponse(formRepository.save(e));
        }
        return toFormResponse(
                formRepository.save(MmFormEntity.builder().typeId(rq.getTypeId()).jsonConfig(rq.getJsonConfig()).build()));
    }

    @Transactional(readOnly = true)
    public MmFormResponse getFormByType(Long typeId) {
        loadType(typeId);
        return formRepository.findByTypeId(typeId).map(this::toFormResponse)
                .orElseThrow(() -> new ResourceNotFoundException("MmForm", typeId));
    }

    public void deleteForm(Long id) {
        formRepository.deleteById(loadForm(id).getId());
    }

    // --- Associations ---

    public MmAssociationResponse createAssociation(@Valid MmAssociationRequest rq) {
        loadType(rq.getSourceTypeId());
        loadType(rq.getTargetTypeId());
        return toAssociationResponse(associationRepository.save(MmAssociationEntity.builder()
                .sourceTypeId(rq.getSourceTypeId())
                .targetTypeId(rq.getTargetTypeId())
                .associationType(rq.getAssociationType())
                .build()));
    }

    @Transactional(readOnly = true)
    public PageResponse<MmAssociationResponse> listAssociationsForSource(Long sourceTypeId, Pageable pageable) {
        loadType(sourceTypeId);
        return PageResponse.of(associationRepository.findBySourceTypeId(sourceTypeId, pageable).map(this::toAssociationResponse));
    }

    public void deleteAssociation(Long id) {
        associationRepository.delete(
                associationRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("MmAssociation", id)));
    }

    // --- Mandatory aspects ---

    public MmMandatoryAspectResponse addMandatoryAspect(@Valid MmMandatoryAspectRequest rq) {
        loadType(rq.getTypeId());
        loadAspect(rq.getAspectId());
        if (mandatoryAspectRepository.existsByTypeIdAndAspectId(rq.getTypeId(), rq.getAspectId())) {
            throw new DuplicateResourceException("MandatoryAspect", rq.getTypeId() + "::" + rq.getAspectId());
        }
        MmMandatoryAspectEntity e =
                MmMandatoryAspectEntity.builder()
                        .typeId(rq.getTypeId())
                        .aspectId(rq.getAspectId())
                        .displayOrder(rq.getDisplayOrder() != null ? rq.getDisplayOrder() : 0)
                        .build();
        return toMandatoryResponse(mandatoryAspectRepository.save(e));
    }

    public void removeMandatoryAspect(Long typeId, Long aspectId) {
        mandatoryAspectRepository.deleteByTypeIdAndAspectId(typeId, aspectId);
    }

    @Transactional(readOnly = true)
    public List<MmMandatoryAspectResponse> listMandatory(Long typeId) {
        loadType(typeId);
        return mandatoryAspectRepository.findByTypeIdOrderByDisplayOrderAsc(typeId).stream()
                .map(this::toMandatoryResponse)
                .collect(Collectors.toList());
    }

    // --- Search indexing hints ---

    @Transactional(readOnly = true)
    public List<MmPropertyResponse> searchableFieldCatalog(String query) {
        var all = propertyRepository.findAll().stream().filter(MmPropertyEntity::getSearchable);
        String qlow = query == null ? "" : query.toLowerCase();
        return all
                .filter(p -> qlow.isEmpty()
                        || p.getCode().toLowerCase().contains(qlow)
                        || p.getName().toLowerCase().contains(qlow))
                .map(this::toPropResponsePlain)
                .collect(Collectors.toList());
    }

    // --- internals ---

    private void notifyModel(Long modelId, String code, String action) {
        if (modelId != null && code != null) {
            eventPublisher.publishModelUpdated(modelId, code, action);
        }
    }

    private MmModelEntity loadModel(Long id) {
        return modelRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("MmModel", id));
    }

    private MmDocumentTypeEntity loadType(Long id) {
        return documentTypeRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("MmDocumentType", id));
    }

    private MmAspectEntity loadAspect(Long id) {
        return aspectsRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("MmAspect", id));
    }

    private MmPropertyEntity loadProperty(Long id) {
        return propertyRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("MmProperty", id));
    }

    private MmFormEntity loadForm(Long id) {
        return formRepository.findById(id).orElseThrow(() -> new ResourceNotFoundException("MmForm", id));
    }

    private boolean booleanOr(Boolean b, boolean def) {
        return b != null ? b : def;
    }

    private void entityOwnerGuard(MmPropertyEntity e, MmPropertyRequest rq) {
        if (!(e.getOwnerType() == rq.getOwnerType()) || !(e.getOwnerId().equals(rq.getOwnerId()))) {
            throw new IllegalArgumentException("Cannot change owner of property");
        }
    }

    private void validateConstraint(MmConstraintRequest rq) {
        if (rq.getConstraintType() == MmConstraintType.REGEX && (rq.getRegexPattern() == null || rq.getRegexPattern().isBlank())) {
            throw new IllegalArgumentException("REGEX constraint requires regexPattern");
        }
        if (rq.getConstraintType() == MmConstraintType.LIST && (rq.getValuesJson() == null || rq.getValuesJson().isBlank())) {
            throw new IllegalArgumentException("LIST constraint requires valuesJson");
        }
        if (rq.getConstraintType() == MmConstraintType.MINMAX
                && (rq.getMinValue() == null && rq.getMaxValue() == null)) {
            throw new IllegalArgumentException("MINMAX requires minValue and/or maxValue");
        }
    }

    private void validateJson(String json) {
        try {
            objectMapper.readTree(json);
        } catch (Exception ex) {
            throw new IllegalArgumentException("Invalid json_config: " + ex.getMessage());
        }
    }

    private MmPropertyEntity mapNewProperty(MmPropertyRequest rq) {
        return MmPropertyEntity.builder()
                .ownerType(rq.getOwnerType())
                .ownerId(rq.getOwnerId())
                .name(rq.getName())
                .code(rq.getCode())
                .dataType(rq.getDataType())
                .required(booleanOr(rq.getRequired(), false))
                .searchable(booleanOr(rq.getSearchable(), true))
                .indexed(booleanOr(rq.getIndexed(), true))
                .multiple(booleanOr(rq.getMultiple(), false))
                .uniqueField(booleanOr(rq.getUniqueField(), false))
                .defaultValue(rq.getDefaultValue())
                .displayOrder(rq.getDisplayOrder() != null ? rq.getDisplayOrder() : 0)
                .uiHint(rq.getUiHint())
                .build();
    }

    private void mergeProperty(MmPropertyEntity e, MmPropertyRequest rq) {
        e.setName(rq.getName());
        e.setCode(rq.getCode());
        e.setDataType(rq.getDataType());
        if (rq.getRequired() != null) e.setRequired(rq.getRequired());
        if (rq.getSearchable() != null) e.setSearchable(rq.getSearchable());
        if (rq.getIndexed() != null) e.setIndexed(rq.getIndexed());
        if (rq.getMultiple() != null) e.setMultiple(rq.getMultiple());
        if (rq.getUniqueField() != null) e.setUniqueField(rq.getUniqueField());
        if (rq.getDefaultValue() != null) e.setDefaultValue(rq.getDefaultValue());
        if (rq.getDisplayOrder() != null) e.setDisplayOrder(rq.getDisplayOrder());
        if (rq.getUiHint() != null) e.setUiHint(rq.getUiHint());
    }

    private MmModelResponse toModelResponse(MmModelEntity e) {
        return MmModelResponse.builder()
                .id(e.getId())
                .name(e.getName())
                .code(e.getCode())
                .namespace(e.getNamespace())
                .description(e.getDescription())
                .version(e.getVersion())
                .status(e.getStatus())
                .active(e.getActive())
                .createdAt(e.getCreatedAt())
                .build();
    }

    private MmDocumentTypeResponse toTypeResponse(MmDocumentTypeEntity e) {
        return MmDocumentTypeResponse.builder()
                .id(e.getId())
                .modelId(e.getModelId())
                .name(e.getName())
                .code(e.getCode())
                .parentTypeId(e.getParentTypeId())
                .description(e.getDescription())
                .creatable(e.getCreatable())
                .archiveable(e.getArchiveable())
                .versionable(e.getVersionable())
                .build();
    }

    private MmAspectResponse toAspectResponse(MmAspectEntity e) {
        return MmAspectResponse.builder()
                .id(e.getId())
                .modelId(e.getModelId())
                .name(e.getName())
                .code(e.getCode())
                .description(e.getDescription())
                .build();
    }

    private MmPropertyResponse toPropResponsePlain(MmPropertyEntity p) {
        return MmPropertyResponse.builder()
                .id(p.getId())
                .ownerType(p.getOwnerType())
                .ownerId(p.getOwnerId())
                .name(p.getName())
                .code(p.getCode())
                .dataType(p.getDataType())
                .required(p.getRequired())
                .searchable(p.getSearchable())
                .indexed(p.getIndexed())
                .multiple(p.getMultiple())
                .uniqueField(p.getUniqueField())
                .defaultValue(p.getDefaultValue())
                .displayOrder(p.getDisplayOrder())
                .uiHint(p.getUiHint())
                .inherited(false)
                .build();
    }

    private MmConstraintResponse toConstraintResponse(MmConstraintEntity e) {
        return MmConstraintResponse.builder()
                .id(e.getId())
                .propertyId(e.getPropertyId())
                .constraintType(e.getConstraintType())
                .valuesJson(e.getValuesJson())
                .regexPattern(e.getRegexPattern())
                .minValue(e.getMinValue())
                .maxValue(e.getMaxValue())
                .errorMessage(e.getErrorMessage())
                .build();
    }

    private MmFormResponse toFormResponse(MmFormEntity e) {
        return MmFormResponse.builder().id(e.getId()).typeId(e.getTypeId()).jsonConfig(e.getJsonConfig()).build();
    }

    private MmAssociationResponse toAssociationResponse(MmAssociationEntity e) {
        return MmAssociationResponse.builder()
                .id(e.getId())
                .sourceTypeId(e.getSourceTypeId())
                .targetTypeId(e.getTargetTypeId())
                .associationType(e.getAssociationType())
                .build();
    }

    private MmMandatoryAspectResponse toMandatoryResponse(MmMandatoryAspectEntity e) {
        return MmMandatoryAspectResponse.builder()
                .id(e.getId())
                .typeId(e.getTypeId())
                .aspectId(e.getAspectId())
                .displayOrder(e.getDisplayOrder())
                .build();
    }
}
