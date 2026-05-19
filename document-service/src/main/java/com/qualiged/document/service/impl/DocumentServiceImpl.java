package com.qualiged.document.service.impl;

import com.qualiged.document.dto.DocumentCreateRequest;
import com.qualiged.document.dto.DocumentResponse;
import com.qualiged.document.dto.DocumentSearchResponse;
import com.qualiged.document.dto.DocumentStatusUpdateRequest;
import com.qualiged.document.dto.DocumentUpdateRequest;
import com.qualiged.document.dto.DocumentVersionResponse;
import com.qualiged.document.entity.Document;
import com.qualiged.document.entity.DocumentStatus;
import com.qualiged.document.entity.DocumentVersion;
import com.qualiged.document.exception.NotFoundException;
import com.qualiged.document.repository.DocumentRepository;
import com.qualiged.document.repository.DocumentSearchPage;
import com.qualiged.document.service.DocumentService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class DocumentServiceImpl implements DocumentService {

    private final DocumentRepository documentRepository;

    @Value("${upload.directory:./uploads}")
    private String uploadDirectory;

    @Override
    public DocumentResponse createDocument(Long userId, DocumentCreateRequest request) {
        Document document = Document.builder()
                .userId(userId)
                .title(request.getTitle())
                .type(request.getType())
                .author(request.getAuthor())
                .description(request.getDescription())
                .contenu(request.getContenu())
                .dateCreation(LocalDateTime.now())
                .statut(DocumentStatus.EN_ATTENTE)
                .currentVersion(0)
                .build();
        return toResponse(documentRepository.save(document));
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentSearchResponse getDocuments(Long userId, String title, String type, String author, DocumentStatus status, LocalDate fromDate, LocalDate toDate, int page, int size, boolean archived, boolean deleted, String sort, String direction) {
        Pageable pageable = buildPageable(page, size, sort, direction, StringUtils.hasText(title));
        DocumentStatus effectiveStatus = archived ? DocumentStatus.ARCHIVE : status;
        LocalDateTime fromDateTime = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDateTime = toDate != null ? toDate.atTime(LocalTime.MAX) : null;
        DocumentSearchPage searchPage = documentRepository.searchAccessible(
                userId,
                normalize(title),
                normalize(type),
                normalize(author),
                effectiveStatus,
                fromDateTime,
                toDateTime,
                deleted,
                pageable
        );
        var resultPage = searchPage.page();
        var scores = searchPage.relevanceByDocumentId();
        return DocumentSearchResponse.builder()
                .items(resultPage.getContent().stream()
                        .map(d -> toResponse(d, scores.get(d.getId())))
                        .toList())
                .page(resultPage.getNumber())
                .size(resultPage.getSize())
                .totalElements(resultPage.getTotalElements())
                .totalPages(resultPage.getTotalPages())
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public DocumentResponse getDocument(Long userId, Long id) {
        return toResponse(getOwnedDocument(userId, id));
    }

    @Override
    public DocumentResponse updateDocument(Long userId, Long id, DocumentUpdateRequest request) {
        Document document = getOwnedDocument(userId, id);
        document.setTitle(request.getTitle());
        document.setType(request.getType());
        document.setAuthor(request.getAuthor());
        document.setDescription(request.getDescription());
        document.setContenu(request.getContenu());
        return toResponse(documentRepository.save(document));
    }

    @Override
    public void deleteDocument(Long userId, Long id) {
        softDeleteDocument(userId, id);
    }

    @Override
    public DocumentResponse uploadDocument(Long userId, Long id, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Le fichier est obligatoire");
        }

        Document document = getOwnedDocument(userId, id);
        int nextVersion = document.getCurrentVersion() + 1;
        Path targetPath = buildTargetPath(userId, id, nextVersion, file.getOriginalFilename());
        storeFile(file, targetPath);

        DocumentVersion version = DocumentVersion.builder()
                .document(document)
                .versionNumber(nextVersion)
                .fileName(StringUtils.hasText(file.getOriginalFilename()) ? file.getOriginalFilename() : "document")
                .author(document.getAuthor())
                .storedPath(targetPath.toString())
                .uploadedAt(LocalDateTime.now())
                .build();

        document.getVersions().add(version);
        document.setCurrentVersion(nextVersion);
        document.setCurrentFileName(version.getFileName());
        document.setCurrentStoredPath(version.getStoredPath());
        return toResponse(documentRepository.save(document));
    }

    @Override
    public DocumentResponse uploadNewDocument(Long userId, MultipartFile file, String title, String type, String author) {
        if (!StringUtils.hasText(title) || !StringUtils.hasText(type) || !StringUtils.hasText(author)) {
            throw new IllegalArgumentException("Titre, type et auteur sont obligatoires");
        }
        Document document = Document.builder()
                .userId(userId)
                .title(title)
                .type(type)
                .author(author)
                .dateCreation(LocalDateTime.now())
                .statut(DocumentStatus.EN_ATTENTE)
                .currentVersion(0)
                .deleted(false)
                .build();
        Document saved = documentRepository.save(document);
        return uploadDocument(userId, saved.getId(), file);
    }

    @Override
    @Transactional(readOnly = true)
    public Resource downloadCurrentDocument(Long userId, Long id) {
        Document document = getOwnedDocument(userId, id);
        if (!StringUtils.hasText(document.getCurrentStoredPath())) {
            throw new NotFoundException("Aucun fichier n'est associé à ce document");
        }
        PathResource resource = new PathResource(Paths.get(document.getCurrentStoredPath()));
        if (!resource.exists() || !resource.isReadable()) {
            throw new NotFoundException("Fichier introuvable");
        }
        return resource;
    }

    @Override
    @Transactional(readOnly = true)
    public Resource downloadVersion(Long userId, Long id, Long versionId) {
        Document document = getOwnedDocument(userId, id);
        DocumentVersion version = document.getVersions().stream()
                .filter(v -> versionId.equals(v.getId()))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Version introuvable"));
        PathResource resource = new PathResource(Paths.get(version.getStoredPath()));
        if (!resource.exists() || !resource.isReadable()) {
            throw new NotFoundException("Fichier de version introuvable");
        }
        return resource;
    }

    @Override
    public DocumentResponse changeStatus(Long userId, Long id, DocumentStatusUpdateRequest request) {
        Document document = getOwnedDocument(userId, id);
        DocumentStatus newStatus = request.getStatut();
        if (newStatus == null) {
            throw new IllegalArgumentException("Le statut est obligatoire");
        }
        if (document.getStatut() == DocumentStatus.EN_ATTENTE) {
            if (newStatus != DocumentStatus.VALIDE && newStatus != DocumentStatus.REJETE) {
                throw new IllegalArgumentException("Depuis EN_ATTENTE seules les transitions VALIDE/REJETE sont autorisees");
            }
        }
        document.setStatut(newStatus);
        if (newStatus == DocumentStatus.VALIDE || newStatus == DocumentStatus.REJETE) {
            document.setValidationDate(LocalDateTime.now());
            document.setValidationComment(request.getValidationComment());
        }
        return toResponse(documentRepository.save(document));
    }

    @Override
    public DocumentResponse archiveDocument(Long userId, Long id) {
        Document document = getOwnedDocument(userId, id);
        document.setStatut(DocumentStatus.ARCHIVE);
        return toResponse(documentRepository.save(document));
    }

    @Override
    public DocumentResponse restoreDocument(Long userId, Long id) {
        Document document = getOwnedDocument(userId, id);
        if (document.isDeleted()) {
            document.setDeleted(false);
        }
        document.setStatut(DocumentStatus.EN_ATTENTE);
        return toResponse(documentRepository.save(document));
    }

    @Override
    public void softDeleteDocument(Long userId, Long id) {
        Document document = getOwnedDocument(userId, id);
        document.setDeleted(true);
        documentRepository.save(document);
    }

    @Override
    public void hardDeleteDocument(Long userId, Long id) {
        Document document = getOwnedDocument(userId, id);
        for (DocumentVersion version : document.getVersions()) {
            deletePhysicalFile(version.getStoredPath());
        }
        documentRepository.delete(document);
    }

    private Document getOwnedDocument(Long userId, Long id) {
        return documentRepository.findAccessibleById(id, userId)
                .orElseThrow(() -> new NotFoundException("Document non trouvé"));
    }

    private Path buildTargetPath(Long userId, Long documentId, Integer version, String originalFileName) {
        String safeName = StringUtils.hasText(originalFileName) ? originalFileName : "document.bin";
        String generatedName = version + "_" + UUID.randomUUID() + "_" + safeName.replace(" ", "_");
        Path folder = Paths.get(uploadDirectory, "user_" + userId, "document_" + documentId);
        try {
            Files.createDirectories(folder);
        } catch (IOException e) {
            throw new RuntimeException("Impossible de créer le répertoire de stockage", e);
        }
        return folder.resolve(generatedName);
    }

    private void storeFile(MultipartFile file, Path targetPath) {
        try {
            Files.copy(file.getInputStream(), targetPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Erreur lors de l'enregistrement du fichier", e);
        }
    }

    private void deletePhysicalFile(String storedPath) {
        if (!StringUtils.hasText(storedPath)) {
            return;
        }
        try {
            Files.deleteIfExists(Paths.get(storedPath));
        } catch (IOException ignored) {
            // Suppression logique prioritaire; fichier physique best effort.
        }
    }

    private DocumentResponse toResponse(Document document) {
        return toResponse(document, null);
    }

    private DocumentResponse toResponse(Document document, Double relevanceScore) {
        return DocumentResponse.builder()
                .id(document.getId())
                .title(document.getTitle())
                .description(document.getDescription())
                .contenu(document.getContenu())
                .type(document.getType())
                .author(document.getAuthor())
                .dateCreation(document.getDateCreation())
                .statut(document.getStatut())
                .currentVersion(document.getCurrentVersion())
                .currentFileName(document.getCurrentFileName())
                .validationComment(document.getValidationComment())
                .validationDate(document.getValidationDate())
                .deleted(document.isDeleted())
                .relevanceScore(relevanceScore)
                .versions(document.getVersions().stream().map(v -> DocumentVersionResponse.builder()
                        .id(v.getId())
                        .versionNumber(v.getVersionNumber())
                        .fileName(v.getFileName())
                        .uploadedAt(v.getUploadedAt())
                        .build()).toList())
                .build();
    }

    private String normalize(String value) {
        return StringUtils.hasText(value) ? value : null;
    }

    private static Pageable buildPageable(int page, int size, String sort, String direction, boolean textSearchActive) {
        int p = Math.max(page, 0);
        int s = Math.max(size, 1);
        if (!StringUtils.hasText(sort)) {
            if (textSearchActive) {
                return PageRequest.of(p, s, Sort.by(Sort.Direction.DESC, "relevanceScore"));
            }
            return PageRequest.of(p, s);
        }
        Sort.Direction dir = Sort.Direction.DESC;
        if (StringUtils.hasText(direction)) {
            try {
                dir = Sort.Direction.fromString(direction.trim());
            } catch (IllegalArgumentException ignored) {
                // keep default DESC
            }
        }
        return PageRequest.of(p, s, Sort.by(dir, sort.trim()));
    }
}
