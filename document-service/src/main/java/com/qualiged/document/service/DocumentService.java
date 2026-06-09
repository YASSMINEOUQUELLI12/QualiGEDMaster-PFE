package com.qualiged.document.service;

import com.qualiged.document.dto.DocumentCreateRequest;
import com.qualiged.document.dto.DocumentResponse;
import com.qualiged.document.dto.DocumentSearchResponse;
import com.qualiged.document.dto.DocumentStatusUpdateRequest;
import com.qualiged.document.dto.DocumentUpdateRequest;
import com.qualiged.document.entity.DocumentStatus;
import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.time.LocalDate;

public interface DocumentService {
    DocumentResponse createDocument(Long userId, DocumentCreateRequest request);

    DocumentSearchResponse getDocuments(Long userId, String role, String title, String type, String author, DocumentStatus status, LocalDate fromDate, LocalDate toDate, int page, int size, boolean archived, boolean deleted, String sort, String direction);

    DocumentResponse getDocument(Long userId, Long id);

    DocumentResponse updateDocument(Long userId, Long id, DocumentUpdateRequest request);

    void deleteDocument(Long userId, String role, Long id);

    DocumentResponse uploadDocument(Long userId, Long id, MultipartFile file);

    DocumentResponse uploadNewDocument(Long userId, MultipartFile file, String title, String type, String author);

    /**
     * Enregistre le résultat d'une conversion comme nouvelle version du document source.
     */
    DocumentResponse registerConvertedDocument(Long userId, Long sourceDocumentId, MultipartFile file, String targetFormat);

    Resource downloadCurrentDocument(Long userId, Long id);

    Resource downloadVersion(Long userId, Long id, Long versionId);

    /**
     * Restaure une version antérieure en créant une nouvelle version courante (copie du fichier).
     */
    DocumentResponse restoreVersionAsCurrent(Long userId, Long id, Long versionId);

    DocumentResponse changeStatus(Long userId, Long id, DocumentStatusUpdateRequest request);

    DocumentResponse archiveDocument(Long userId, Long id);

    DocumentResponse restoreDocument(Long userId, Long id);

    void softDeleteDocument(Long userId, String role, Long id);

    void hardDeleteDocument(Long userId, Long id);
}
