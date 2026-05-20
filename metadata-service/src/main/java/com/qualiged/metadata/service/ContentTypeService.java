package com.qualiged.metadata.service;

import com.qualiged.metadata.dto.request.ContentTypeRequest;
import com.qualiged.metadata.dto.response.*;
import com.qualiged.metadata.entity.*;
import com.qualiged.metadata.exception.ResourceNotFoundException;
import com.qualiged.metadata.exception.DuplicateResourceException;
import com.qualiged.metadata.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class ContentTypeService {

    private final ContentTypeRepository contentTypeRepository;
    private final MetadataModelRepository metadataModelRepository;

    public ContentTypeResponse create(ContentTypeRequest request, String createdBy) {
        if (contentTypeRepository.existsByTechnicalName(request.getTechnicalName())) {
            throw new DuplicateResourceException("ContentType", request.getTechnicalName());
        }

        MetadataModel model = metadataModelRepository.findByTechnicalName(request.getModelTechnicalName())
                .orElseThrow(() -> new ResourceNotFoundException("MetadataModel", request.getModelTechnicalName()));

        ContentType contentType = ContentType.builder()
                .technicalName(request.getTechnicalName())
                .displayName(request.getDisplayName())
                .description(request.getDescription())
                .icon(request.getIcon())
                .color(request.getColor())
                .displayOrder(request.getDisplayOrder())
                .model(model)
                .createdBy(createdBy)
                .build();

        ContentType saved = contentTypeRepository.save(contentType);
        return mapToResponse(saved);
    }

    public ContentTypeResponse update(Long id, ContentTypeRequest request) {
        ContentType contentType = findByIdOrThrow(id);

        if (!contentType.getTechnicalName().equals(request.getTechnicalName())
                && contentTypeRepository.existsByTechnicalName(request.getTechnicalName())) {
            throw new DuplicateResourceException("ContentType", request.getTechnicalName());
        }

        contentType.setTechnicalName(request.getTechnicalName());
        contentType.setDisplayName(request.getDisplayName());
        contentType.setDescription(request.getDescription());
        contentType.setIcon(request.getIcon());
        contentType.setColor(request.getColor());
        contentType.setDisplayOrder(request.getDisplayOrder());

        ContentType saved = contentTypeRepository.save(contentType);
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public ContentTypeResponse findById(Long id) {
        ContentType contentType = findByIdOrThrow(id);
        return mapToResponse(contentType);
    }

    @Transactional(readOnly = true)
    public ContentTypeResponse findByTechnicalName(String technicalName) {
        ContentType contentType = contentTypeRepository.findByTechnicalNameWithFieldsAndSections(technicalName)
                .orElseThrow(() -> new ResourceNotFoundException("ContentType", technicalName));
        return mapToResponseWithDetails(contentType);
    }

    @Transactional(readOnly = true)
    public PageResponse<ContentTypeResponse> findAll(Pageable pageable) {
        Page<ContentType> page = contentTypeRepository.findAll(pageable);
        return PageResponse.of(page.map(this::mapToResponse));
    }

    public void delete(Long id) {
        ContentType contentType = findByIdOrThrow(id);
        contentTypeRepository.delete(contentType);
    }

    private ContentType findByIdOrThrow(Long id) {
        return contentTypeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("ContentType", id));
    }

    private ContentTypeResponse mapToResponse(ContentType contentType) {
        Long parentId = null;
        String parentTechnicalName = null;
        if (contentType.getParentType() != null) {
            ContentType p = contentType.getParentType();
            parentId = p.getId();
            parentTechnicalName = p.getTechnicalName();
        }

        return ContentTypeResponse.builder()
                .id(contentType.getId())
                .technicalName(contentType.getTechnicalName())
                .displayName(contentType.getDisplayName())
                .description(contentType.getDescription())
                .status(contentType.getStatus())
                .isActive(contentType.getIsActive())
                .icon(contentType.getIcon())
                .color(contentType.getColor())
                .displayOrder(contentType.getDisplayOrder())
                .parentTypeId(parentId)
                .parentTypeName(parentTechnicalName)
                .modelTechnicalName(contentType.getModel() != null ? contentType.getModel().getTechnicalName() : null)
                .createdAt(contentType.getCreatedAt())
                .updatedAt(contentType.getUpdatedAt())
                .createdBy(contentType.getCreatedBy())
                .build();
    }

    private ContentTypeResponse mapToResponseWithDetails(ContentType contentType) {
        ContentTypeResponse response = mapToResponse(contentType);

        if (contentType.getFields() != null) {
            response.setFields(contentType.getFields().stream()
                    .map(this::mapFieldToResponse)
                    .collect(Collectors.toList()));
        }

        if (contentType.getFormSections() != null) {
            response.setSections(contentType.getFormSections().stream()
                    .map(this::mapSectionToResponse)
                    .collect(Collectors.toList()));
        }

        return response;
    }

    private MetadataFieldResponse mapFieldToResponse(MetadataField field) {
        return MetadataFieldResponse.builder()
                .id(field.getId())
                .fieldName(field.getFieldName())
                .label(field.getLabel())
                .placeholder(field.getPlaceholder())
                .dataType(field.getDataType())
                .dataTypeLabel(field.getDataType().getLabel())
                .uiComponent(field.getUiComponent())
                .required(field.getRequired())
                .searchable(field.getSearchable())
                .filterable(field.getFilterable())
                .sortable(field.getSortable())
                .indexed(field.getIndexed())
                .unique(field.getUnique())
                .readOnly(field.getReadOnly())
                .hidden(field.getHidden())
                .defaultValue(field.getDefaultValue())
                .regex(field.getRegex())
                .regexMessage(field.getRegexMessage())
                .minValue(field.getMinValue())
                .maxValue(field.getMaxValue())
                .minLength(field.getMinLength())
                .maxLength(field.getMaxLength())
                .section(field.getSection())
                .displayOrder(field.getDisplayOrder())
                .contentTypeId(field.getContentType().getId())
                .contentTypeName(field.getContentType().getTechnicalName())
                .createdAt(field.getCreatedAt())
                .updatedAt(field.getUpdatedAt())
                .build();
    }

    private FormSectionResponse mapSectionToResponse(FormSection section) {
        return FormSectionResponse.builder()
                .id(section.getId())
                .sectionName(section.getSectionName())
                .label(section.getLabel())
                .description(section.getDescription())
                .icon(section.getIcon())
                .displayOrder(section.getDisplayOrder())
                .collapsible(section.getCollapsible())
                .collapsed(section.getCollapsed())
                .build();
    }
}
