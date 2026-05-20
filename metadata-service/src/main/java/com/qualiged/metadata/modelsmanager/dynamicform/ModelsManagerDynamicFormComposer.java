package com.qualiged.metadata.modelsmanager.dynamicform;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.qualiged.metadata.modelsmanager.dto.MmPropertyResponse;
import com.qualiged.metadata.modelsmanager.entity.MmDocumentTypeEntity;
import com.qualiged.metadata.modelsmanager.entity.MmFormEntity;
import com.qualiged.metadata.modelsmanager.repository.MmDocumentTypeRepository;
import com.qualiged.metadata.modelsmanager.repository.MmFormRepository;
import com.qualiged.metadata.modelsmanager.service.ModelsManagerInheritedPropertyComposer;
import com.qualiged.metadata.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Builds dynamic form payloads for Angular ({@code type}, {@code tabs}, {@code fields}).
 */
@Component
@RequiredArgsConstructor
public class ModelsManagerDynamicFormComposer {

    private final ObjectMapper objectMapper;
    private final MmDocumentTypeRepository documentTypeRepository;
    private final MmFormRepository formRepository;
    private final ModelsManagerInheritedPropertyComposer inheritedComposer;

    public JsonNode compose(Long documentTypeId) {
        MmDocumentTypeEntity type = documentTypeRepository.findById(documentTypeId)
                .orElseThrow(() -> new ResourceNotFoundException("MmDocumentType", documentTypeId));

        Optional<MmFormEntity> cfg = formRepository.findByTypeId(documentTypeId);
        ObjectNode root = objectMapper.createObjectNode();
        root.put("type", type.getCode());

        JsonNode tabsNode;
        ArrayNode extras = objectMapper.createArrayNode();
        if (cfg.isPresent()) {
            try {
                JsonNode stored = objectMapper.readTree(cfg.get().getJsonConfig());
                JsonNode tpath = stored.path("tabs");
                tabsNode = tpath.isArray() && !tpath.isEmpty() ? tpath : defaultTabs();
                if (stored.path("fields").isArray()) {
                    extras = (ArrayNode) stored.path("fields");
                }
            } catch (Exception e) {
                tabsNode = defaultTabs();
            }
        } else {
            tabsNode = defaultTabs();
        }
        root.set("tabs", tabsNode);

        ArrayNode merged = objectMapper.createArrayNode();
        for (MmPropertyResponse p : inheritedComposer.collectWithInheritance(documentTypeId)) {
            merged.add(propertyToControl(p));
        }
        for (JsonNode n : extras) {
            merged.add(n.deepCopy());
        }

        root.set("fields", merged);
        return root;
    }

    private ArrayNode defaultTabs() {
        ArrayNode tabs = objectMapper.createArrayNode();
        ObjectNode t = tabs.addObject();
        t.put("id", "general");
        t.put("title", "General");
        return tabs;
    }

    private ObjectNode propertyToControl(MmPropertyResponse p) {
        ObjectNode n = objectMapper.createObjectNode();
        n.put("code", p.getCode());
        n.put("label", p.getName());
        n.put("dataType", p.getDataType());
        n.put("control", mapUi(p.getUiHint(), p.getDataType()));
        n.put("required", Boolean.TRUE.equals(p.getRequired()));
        n.put("searchable", Boolean.TRUE.equals(p.getSearchable()));
        n.put("multiple", Boolean.TRUE.equals(p.getMultiple()));
        n.put("inherited", Boolean.TRUE.equals(p.getInherited()));
        if (p.getDefaultValue() != null) {
            n.put("defaultValue", p.getDefaultValue());
        }
        return n;
    }

    private String mapUi(String hint, String dataType) {
        if (hint != null && !hint.isBlank()) {
            return hint;
        }
        if (dataType == null) return "textbox";
        return switch (dataType.toUpperCase()) {
            case "TEXTAREA" -> "textarea";
            case "BOOLEAN" -> "checkbox";
            case "NUMBER", "INTEGER", "DOUBLE" -> "number";
            case "DATE" -> "datepicker";
            case "DATETIME" -> "datetime";
            case "SELECT" -> "select";
            case "MULTI_SELECT", "MULTISELECT" -> "multiselect";
            case "FILE" -> "upload";
            default -> "textbox";
        };
    }
}
