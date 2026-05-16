package com.qualiged.metadata.service;

import com.qualiged.metadata.dto.request.MetadataFieldRequest;
import com.qualiged.metadata.dto.response.ConstraintResponse;
import com.qualiged.metadata.dto.response.MetadataFieldResponse;
import com.qualiged.metadata.entity.MetadataField;
import com.qualiged.metadata.entity.FieldConstraint;
import com.qualiged.metadata.entity.ContentType;
import com.qualiged.metadata.exception.ResourceNotFoundException;
import com.qualiged.metadata.repository.MetadataFieldRepository;
import com.qualiged.metadata.repository.ContentTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class MetadataFieldService {

    private final MetadataFieldRepository metadataFieldRepository;
    private final ContentTypeRepository contentTypeRepository;

    public MetadataFieldResponse create(MetadataFieldRequest request) {
        ContentType contentType = contentTypeRepository.findById(request.getContentTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("ContentType", request.getContentTypeId()));

        MetadataField field = MetadataField.builder()
                .fieldName(request.getFieldName())
                .label(request.getLabel())
                .placeholder(request.getPlaceholder())
                .dataType(request.getDataType())
                .uiComponent(request.getUiComponent())
                .required(request.getRequired() != null ? request.getRequired() : false)
                .searchable(request.getSearchable() != null ? request.getSearchable() : true)
                .filterable(request.getFilterable() != null ? request.getFilterable() : true)
                .sortable(request.getSortable() != null ? request.getSortable() : false)
                .indexed(request.getIndexed() != null ? request.getIndexed() : true)
                .unique(request.getUnique() != null ? request.getUnique() : false)
                .readOnly(request.getReadOnly() != null ? request.getReadOnly() : false)
                .hidden(request.getHidden() != null ? request.getHidden() : false)
                .defaultValue(request.getDefaultValue())
                .regex(request.getRegex())
                .regexMessage(request.getRegexMessage())
                .minValue(request.getMinValue())
                .maxValue(request.getMaxValue())
                .minLength(request.getMinLength())
                .maxLength(request.getMaxLength())
                .displayOrder(request.getDisplayOrder())
                .section(request.getSection())
                .helpText(request.getHelpText())
                .tooltip(request.getTooltip())
                .contentType(contentType)
                .build();

        MetadataField saved = metadataFieldRepository.save(field);
        return mapToResponse(saved);
    }

    public MetadataFieldResponse update(Long id, MetadataFieldRequest request) {
        MetadataField field = findByIdOrThrow(id);

        field.setFieldName(request.getFieldName());
        field.setLabel(request.getLabel());
        field.setPlaceholder(request.getPlaceholder());
        field.setDataType(request.getDataType());
        field.setUiComponent(request.getUiComponent());
        if (request.getRequired() != null) field.setRequired(request.getRequired());
        if (request.getSearchable() != null) field.setSearchable(request.getSearchable());
        if (request.getFilterable() != null) field.setFilterable(request.getFilterable());
        if (request.getSection() != null) field.setSection(request.getSection());
        if (request.getDisplayOrder() != null) field.setDisplayOrder(request.getDisplayOrder());

        MetadataField saved = metadataFieldRepository.save(field);
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public MetadataFieldResponse findById(Long id) {
        MetadataField field = metadataFieldRepository.findByIdWithConstraints(id)
                .orElseThrow(() -> new ResourceNotFoundException("MetadataField", id));
        return mapToResponseWithConstraints(field);
    }

    @Transactional(readOnly = true)
    public List<MetadataFieldResponse> findByContentTypeId(Long contentTypeId) {
        List<MetadataField> fields = metadataFieldRepository.findByContentTypeId(contentTypeId);
        return fields.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    @Transactional(readOnly = true)
    public List<MetadataFieldResponse> findByContentTypeTechnicalName(String technicalName) {
        List<MetadataField> fields = metadataFieldRepository.findByContentTypeTechnicalName(technicalName);
        return fields.stream().map(this::mapToResponse).collect(Collectors.toList());
    }

    public void delete(Long id) {
        MetadataField field = findByIdOrThrow(id);
        metadataFieldRepository.delete(field);
    }

    private MetadataField findByIdOrThrow(Long id) {
        return metadataFieldRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("MetadataField", id));
    }

    private MetadataFieldResponse mapToResponse(MetadataField field) {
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
                .displayOrder(field.getDisplayOrder())
                .section(field.getSection())
                .helpText(field.getHelpText())
                .tooltip(field.getTooltip())
                .contentTypeId(field.getContentType().getId())
                .contentTypeName(field.getContentType().getTechnicalName())
                .createdAt(field.getCreatedAt())
                .updatedAt(field.getUpdatedAt())
                .build();
    }

    private MetadataFieldResponse mapToResponseWithConstraints(MetadataField field) {
        MetadataFieldResponse response = mapToResponse(field);
        if (field.getConstraints() != null) {
            response.setConstraints(field.getConstraints().stream()
                    .map(this::mapConstraintToResponse)
                    .collect(Collectors.toList()));
        }
        return response;
    }

    private ConstraintResponse mapConstraintToResponse(FieldConstraint constraint) {
        return ConstraintResponse.builder()
                .id(constraint.getId())
                .constraintType(constraint.getConstraintType())
                .value(constraint.getValue())
                .errorMessage(constraint.getErrorMessage())
                .isActive(constraint.getIsActive())
                .build();
    }
}
