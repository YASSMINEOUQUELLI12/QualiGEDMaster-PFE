package com.qualiged.metadata.service;

import com.qualiged.metadata.dto.request.DocumentMetadataRequest;
import com.qualiged.metadata.dto.response.DocumentMetadataResponse;
import com.qualiged.metadata.entity.DocumentMetadata;
import com.qualiged.metadata.entity.MetadataField;
import com.qualiged.metadata.exception.ResourceNotFoundException;
import com.qualiged.metadata.repository.DocumentMetadataRepository;
import com.qualiged.metadata.repository.MetadataFieldRepository;
import com.qualiged.metadata.repository.ContentTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional
public class DocumentMetadataService {

    private final DocumentMetadataRepository documentMetadataRepository;
    private final MetadataFieldRepository metadataFieldRepository;
    private final ContentTypeRepository contentTypeRepository;

    public DocumentMetadataResponse saveMetadata(DocumentMetadataRequest request, String createdBy) {
        List<DocumentMetadata> savedMetadata = new ArrayList<>();

        if (request.getValues() != null) {
            for (DocumentMetadataRequest.MetadataValue mv : request.getValues()) {
                DocumentMetadata existing = documentMetadataRepository
                        .findByDocumentIdAndFieldName(request.getDocumentId(), mv.getFieldName())
                        .orElse(null);

                if (existing != null) {
                    // Update existing - mark as not latest and create new version
                    existing.setIsLatest(false);
                    documentMetadataRepository.save(existing);

                    // Create new version
                    DocumentMetadata newMetadata = DocumentMetadata.builder()
                            .documentId(request.getDocumentId())
                            .fieldId(mv.getFieldId() != null ? mv.getFieldId() : existing.getFieldId())
                            .fieldName(mv.getFieldName())
                            .value(mv.getValue())
                            .valueHistory("[" + existing.getValue() + "]")
                            .version(existing.getVersion() + 1)
                            .isLatest(true)
                            .createdAt(LocalDateTime.now())
                            .createdBy(createdBy)
                            .build();
                    savedMetadata.add(documentMetadataRepository.save(newMetadata));
                } else {
                    // Create new metadata entry
                    Long fieldId = mv.getFieldId();
                    if (fieldId == null) {
                        MetadataField field = metadataFieldRepository.findByFieldName(mv.getFieldName()).orElse(null);
                        fieldId = field != null ? field.getId() : 0L;
                    }

                    DocumentMetadata newMetadata = DocumentMetadata.builder()
                            .documentId(request.getDocumentId())
                            .fieldId(fieldId)
                            .fieldName(mv.getFieldName())
                            .value(mv.getValue())
                            .version(1)
                            .isLatest(true)
                            .createdAt(LocalDateTime.now())
                            .createdBy(createdBy)
                            .build();
                    savedMetadata.add(documentMetadataRepository.save(newMetadata));
                }
}
        }

        return buildResponse(savedMetadata, request.getDocumentId());
    }

    @Transactional(readOnly = true)
    public DocumentMetadataResponse getMetadata(String documentId) {
        List<DocumentMetadata> metadataList = documentMetadataRepository.findByDocumentId(documentId);
        if (metadataList.isEmpty()) {
            throw new ResourceNotFoundException("DocumentMetadata", documentId);
        }
        return buildResponse(metadataList, documentId);
    }

    @Transactional(readOnly = true)
    public List<DocumentMetadataResponse.MetadataValueResponse> getMetadataHistory(String documentId, String fieldName) {
        List<DocumentMetadata> history = documentMetadataRepository.findHistoryByDocumentIdAndFieldName(documentId, fieldName);
        
        return history.stream()
                .map(dm -> DocumentMetadataResponse.MetadataValueResponse.builder()
                        .fieldId(dm.getFieldId())
                        .fieldName(dm.getFieldName())
                        .value(dm.getValue())
                        .build())
                .collect(Collectors.toList());
    }

    public void deleteByDocumentId(String documentId) {
        documentMetadataRepository.deleteByDocumentId(documentId);
    }

    private DocumentMetadataResponse buildResponse(List<DocumentMetadata> metadataList, String documentId) {
        List<DocumentMetadataResponse.MetadataValueResponse> values = metadataList.stream()
                .map(dm -> DocumentMetadataResponse.MetadataValueResponse.builder()
                        .fieldId(dm.getFieldId())
                        .fieldName(dm.getFieldName())
                        .value(dm.getValue())
                        .build())
                .collect(Collectors.toList());

        return DocumentMetadataResponse.builder()
                .documentId(documentId)
                .values(values)
                .createdAt(LocalDateTime.now())
                .build();
    }
}
