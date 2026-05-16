package com.qualiged.metadata.service;

import com.qualiged.metadata.dto.request.ContentTypeRequest;
import com.qualiged.metadata.dto.response.*;
import com.qualiged.metadata.entity.*;
import com.qualiged.metadata.exception.ResourceNotFoundException;
import com.qualiged.metadata.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DynamicFormService {

    private final ContentTypeRepository contentTypeRepository;
    private final ContentTypeAspectRepository contentTypeAspectRepository;
    private final MetadataFieldRepository metadataFieldRepository;
    private final AspectRepository aspectRepository;
    private final FormSectionRepository formSectionRepository;

    public DynamicFormResponse generateForm(String contentTypeName) {
        ContentType contentType = contentTypeRepository.findByTechnicalNameWithFieldsAndSections(contentTypeName)
                .orElseThrow(() -> new ResourceNotFoundException("ContentType", contentTypeName));

        return buildDynamicForm(contentType);
    }

    public DynamicFormResponse generateFormWithAspects(String contentTypeName) {
        ContentType contentType = contentTypeRepository.findByTechnicalNameWithFieldsAndSections(contentTypeName)
                .orElseThrow(() -> new ResourceNotFoundException("ContentType", contentTypeName));

        DynamicFormResponse form = buildDynamicForm(contentType);

        List<ContentTypeAspect> aspects = contentTypeAspectRepository.findByContentTypeTechnicalName(contentTypeName);
        for (ContentTypeAspect cta : aspects) {
            Aspect aspect = cta.getAspect();
            List<AspectField> aspectFields = aspectRepository.findByIdWithFields(aspect.getId())
                    .map(Aspect::getAspectFields)
                    .orElse(List.of());

            for (AspectField af : aspectFields) {
                form.getFields().add(mapAspectFieldToDynamicField(af));
            }
        }

        return form;
    }

    private DynamicFormResponse buildDynamicForm(ContentType contentType) {
        List<DynamicFormResponse.DynamicFieldResponse> fields = contentType.getFields().stream()
                .map(this::mapFieldToDynamicField)
                .collect(Collectors.toList());

        List<FormSectionResponse> sections = contentType.getFormSections().stream()
                .map(this::mapSectionToResponse)
                .collect(Collectors.toList());

        return DynamicFormResponse.builder()
                .contentTypeName(contentType.getTechnicalName())
                .displayName(contentType.getDisplayName())
                .sections(sections)
                .fields(fields)
                .submitEndpoint("/api/v1/documents/" + contentType.getTechnicalName() + "/metadata")
                .updateEndpoint("/api/v1/documents/{documentId}/metadata")
                .build();
    }

    private DynamicFormResponse.DynamicFieldResponse mapFieldToDynamicField(MetadataField field) {
        return DynamicFormResponse.DynamicFieldResponse.builder()
                .fieldName(field.getFieldName())
                .label(field.getLabel())
                .placeholder(field.getPlaceholder())
                .dataType(field.getDataType().name())
                .uiComponent(field.getUiComponent().name())
                .required(field.getRequired())
                .section(field.getSection())
                .displayOrder(field.getDisplayOrder())
                .defaultValue(field.getDefaultValue())
                .regex(field.getRegex())
                .regexMessage(field.getRegexMessage())
                .minValue(field.getMinValue())
                .maxValue(field.getMaxValue())
                .minLength(field.getMinLength())
                .maxLength(field.getMaxLength())
                .helpText(field.getHelpText())
                .tooltip(field.getTooltip())
                .readOnly(field.getReadOnly())
                .hidden(field.getHidden())
                .build();
    }

    private DynamicFormResponse.DynamicFieldResponse mapAspectFieldToDynamicField(AspectField field) {
        return DynamicFormResponse.DynamicFieldResponse.builder()
                .fieldName(field.getFieldName())
                .label(field.getLabel())
                .placeholder(field.getPlaceholder())
                .dataType(field.getDataType().name())
                .uiComponent(field.getUiComponent() != null ? field.getUiComponent().name() : "TEXTBOX")
                .required(field.getRequired())
                .section(field.getSection())
                .displayOrder(field.getDisplayOrder())
                .defaultValue(field.getDefaultValue())
                .regex(field.getRegex())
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
