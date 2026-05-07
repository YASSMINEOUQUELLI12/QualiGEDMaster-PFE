package com.qualiged.document.service;

import com.qualiged.document.dto.DocumentCreateRequest;
import com.qualiged.document.dto.DocumentResponse;
import com.qualiged.document.dto.DocumentStatusUpdateRequest;
import com.qualiged.document.dto.DocumentUpdateRequest;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

public interface DocumentService {
    DocumentResponse createDocument(Long userId, DocumentCreateRequest request);

    List<DocumentResponse> getDocuments(Long userId, String title, String type);

    DocumentResponse getDocument(Long userId, Long id);

    DocumentResponse updateDocument(Long userId, Long id, DocumentUpdateRequest request);

    void deleteDocument(Long userId, Long id);

    DocumentResponse uploadDocument(Long userId, Long id, MultipartFile file);

    Resource downloadCurrentDocument(Long userId, Long id);

    DocumentResponse changeStatus(Long userId, Long id, DocumentStatusUpdateRequest request);
}
