package com.qualiged.metadata.modelsmanager.service;

import com.qualiged.metadata.modelsmanager.domain.MmPropertyOwnerType;
import com.qualiged.metadata.modelsmanager.dto.MmPropertyResponse;
import com.qualiged.metadata.modelsmanager.entity.MmAspectEntity;
import com.qualiged.metadata.modelsmanager.entity.MmDocumentTypeEntity;
import com.qualiged.metadata.modelsmanager.repository.MmAspectRepository;
import com.qualiged.metadata.modelsmanager.repository.MmDocumentTypeRepository;
import com.qualiged.metadata.modelsmanager.repository.MmMandatoryAspectRepository;
import com.qualiged.metadata.modelsmanager.repository.MmPropertyRepository;
import com.qualiged.metadata.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.HashSet;

/**
 * Type inheritance root → leaf; same property {@code code} closer to leaf wins.
 * Mandatory aspect fields use key "{@code aspectCode}:{@code propCode}" to avoid clashes.
 */
@Component
@RequiredArgsConstructor
public class ModelsManagerInheritedPropertyComposer {

    private final MmDocumentTypeRepository documentTypeRepository;
    private final MmAspectRepository aspectRepository;
    private final MmPropertyRepository propertyRepository;
    private final MmMandatoryAspectRepository mandatoryAspectRepository;

    public List<MmPropertyResponse> collectWithInheritance(Long documentTypeId) {
        MmDocumentTypeEntity leaf = documentTypeRepository.findById(documentTypeId)
                .orElseThrow(() -> new ResourceNotFoundException("MmDocumentType", documentTypeId));

        LinkedHashMap<String, MmPropertyResponse> keyed = new LinkedHashMap<>();

        for (MmDocumentTypeEntity ancestor : ancestryRootFirst(leaf)) {
            boolean inherited = !ancestor.getId().equals(documentTypeId);
            for (var entity : propertyRepository.findByOwnerTypeAndOwnerIdOrderByDisplayOrderAsc(
                    MmPropertyOwnerType.DOCUMENT_TYPE, ancestor.getId())) {
                keyed.put(entity.getCode(), map(entity, inherited));
            }
        }

        for (var link : mandatoryAspectRepository.findByTypeIdOrderByDisplayOrderAsc(documentTypeId)) {
            MmAspectEntity aspect = aspectRepository.findById(link.getAspectId())
                    .orElseThrow(() -> new ResourceNotFoundException("MmAspect", link.getAspectId()));
            for (var entity : propertyRepository.findByOwnerTypeAndOwnerIdOrderByDisplayOrderAsc(
                    MmPropertyOwnerType.ASPECT, aspect.getId())) {
                String key = aspect.getCode() + ":" + entity.getCode();
                keyed.put(key, mapAspectField(entity, aspect.getCode()));
            }
        }

        return new ArrayList<>(keyed.values());
    }

    /** Root first … leaf last */
    private List<MmDocumentTypeEntity> ancestryRootFirst(MmDocumentTypeEntity leaf) {
        ArrayList<MmDocumentTypeEntity> reversed = new ArrayList<>();
        MmDocumentTypeEntity cur = leaf;
        Set<Long> guard = new HashSet<>();
        while (cur != null && guard.add(cur.getId())) {
            reversed.add(cur);
            if (cur.getParentTypeId() == null) break;
            cur = documentTypeRepository.findById(cur.getParentTypeId()).orElse(null);
        }
        ArrayList<MmDocumentTypeEntity> ordered = new ArrayList<>();
        for (int i = reversed.size() - 1; i >= 0; i--) {
            ordered.add(reversed.get(i));
        }
        return ordered;
    }

    private MmPropertyResponse map(com.qualiged.metadata.modelsmanager.entity.MmPropertyEntity e, boolean inherited) {
        return MmPropertyResponse.builder()
                .id(e.getId())
                .ownerType(e.getOwnerType())
                .ownerId(e.getOwnerId())
                .name(e.getName())
                .code(e.getCode())
                .dataType(e.getDataType())
                .required(e.getRequired())
                .searchable(e.getSearchable())
                .indexed(e.getIndexed())
                .multiple(e.getMultiple())
                .uniqueField(e.getUniqueField())
                .defaultValue(e.getDefaultValue())
                .displayOrder(e.getDisplayOrder())
                .uiHint(e.getUiHint())
                .inherited(inherited)
                .build();
    }

    private MmPropertyResponse mapAspectField(com.qualiged.metadata.modelsmanager.entity.MmPropertyEntity e, String aspectCode) {
        boolean inh = false;
        return MmPropertyResponse.builder()
                .id(e.getId())
                .ownerType(e.getOwnerType())
                .ownerId(e.getOwnerId())
                .name("[" + aspectCode + "] " + e.getName())
                .code(aspectCode + ":" + e.getCode())
                .dataType(e.getDataType())
                .required(e.getRequired())
                .searchable(e.getSearchable())
                .indexed(e.getIndexed())
                .multiple(e.getMultiple())
                .uniqueField(e.getUniqueField())
                .defaultValue(e.getDefaultValue())
                .displayOrder(e.getDisplayOrder())
                .uiHint(e.getUiHint())
                .inherited(inh)
                .build();
    }
}
