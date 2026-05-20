package com.qualiged.metadata.service;

import com.qualiged.metadata.dto.request.MetadataModelRequest;
import com.qualiged.metadata.dto.response.MetadataModelResponse;
import com.qualiged.metadata.dto.response.PageResponse;
import com.qualiged.metadata.entity.MetadataModel;
import com.qualiged.metadata.exception.ResourceNotFoundException;
import com.qualiged.metadata.exception.DuplicateResourceException;
import com.qualiged.metadata.repository.MetadataModelRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class MetadataModelService {

    private final MetadataModelRepository metadataModelRepository;

    public MetadataModelResponse create(MetadataModelRequest request, String createdBy) {
        if (metadataModelRepository.existsByTechnicalName(request.getTechnicalName())) {
            throw new DuplicateResourceException("MetadataModel", request.getTechnicalName());
        }

        MetadataModel model = MetadataModel.builder()
                .technicalName(request.getTechnicalName())
                .namespace(request.getNamespace())
                .description(request.getDescription())
                .version(request.getVersion() != null ? request.getVersion() : "1.0")
                .createdBy(createdBy)
                .build();

        MetadataModel saved = metadataModelRepository.save(model);
        return mapToResponse(saved);
    }

    public MetadataModelResponse update(Long id, MetadataModelRequest request) {
        MetadataModel model = findByIdOrThrow(id);
        
        if (!model.getTechnicalName().equals(request.getTechnicalName()) 
                && metadataModelRepository.existsByTechnicalName(request.getTechnicalName())) {
            throw new DuplicateResourceException("MetadataModel", request.getTechnicalName());
        }

        model.setTechnicalName(request.getTechnicalName());
        model.setNamespace(request.getNamespace());
        model.setDescription(request.getDescription());
        if (request.getVersion() != null) {
            model.setVersion(request.getVersion());
        }

        MetadataModel saved = metadataModelRepository.save(model);
        return mapToResponse(saved);
    }

    @Transactional(readOnly = true)
    public MetadataModelResponse findById(Long id) {
        MetadataModel model = findByIdOrThrow(id);
        return mapToResponse(model);
    }

    @Transactional(readOnly = true)
    public MetadataModelResponse findByTechnicalName(String technicalName) {
        MetadataModel model = metadataModelRepository.findByTechnicalName(technicalName)
                .orElseThrow(() -> new ResourceNotFoundException("MetadataModel", technicalName));
        return mapToResponse(model);
    }

    @Transactional(readOnly = true)
    public PageResponse<MetadataModelResponse> findAll(Pageable pageable) {
        Page<MetadataModel> page = metadataModelRepository.findAll(pageable);
        return PageResponse.of(page.map(this::mapToResponse));
    }

    public void delete(Long id) {
        MetadataModel model = findByIdOrThrow(id);
        metadataModelRepository.delete(model);
    }

    private MetadataModel findByIdOrThrow(Long id) {
        return metadataModelRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("MetadataModel", id));
    }

    private MetadataModelResponse mapToResponse(MetadataModel model) {
        return MetadataModelResponse.builder()
                .id(model.getId())
                .technicalName(model.getTechnicalName())
                .namespace(model.getNamespace())
                .description(model.getDescription())
                .version(model.getVersion())
                .status(model.getStatus())
                .isActive(model.getIsActive())
                .isSystem(model.getIsSystem())
                .createdAt(model.getCreatedAt())
                .updatedAt(model.getUpdatedAt())
                .createdBy(model.getCreatedBy())
                .updatedBy(model.getUpdatedBy())
                .build();
    }
}
