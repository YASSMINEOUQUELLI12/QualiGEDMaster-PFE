package com.qualiged.document.service.impl;

import com.qualiged.document.dto.DocumentCreateRequest;
import com.qualiged.document.dto.DocumentResponse;
import com.qualiged.document.dto.DocumentStatusUpdateRequest;
import com.qualiged.document.dto.DocumentUpdateRequest;
import com.qualiged.document.dto.DocumentVersionResponse;
import com.qualiged.document.entity.Document;
import com.qualiged.document.entity.DocumentStatus;
import com.qualiged.document.entity.DocumentVersion;
import com.qualiged.document.exception.NotFoundException;
import com.qualiged.document.repository.DocumentRepository;
import com.qualiged.document.service.DocumentService;
import lombok.RequiredArgsConstructor;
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
                .dateCreation(LocalDateTime.now())
                .statut(DocumentStatus.EN_ATTENTE)
                .currentVersion(0)
                .build();
        return toResponse(documentRepository.save(document));
    }

    @Override
    @Transactional(readOnly = true)
    public List<DocumentResponse> getDocuments(Long userId, String title, String type) {
        return documentRepository.search(userId, title, type)
                .stream()
                .map(this::toResponse)
                .toList();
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
        return toResponse(documentRepository.save(document));
    }

    @Override
    public void deleteDocument(Long userId, Long id) {
        Document document = getOwnedDocument(userId, id);
        for (DocumentVersion version : document.getVersions()) {
            deletePhysicalFile(version.getStoredPath());
        }
        documentRepository.delete(document);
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
        return toResponse(documentRepository.save(document));
    }

    private Document getOwnedDocument(Long userId, Long id) {
        return documentRepository.findByIdAndUserId(id, userId)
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
        return DocumentResponse.builder()
                .id(document.getId())
                .title(document.getTitle())
                .type(document.getType())
                .author(document.getAuthor())
                .dateCreation(document.getDateCreation())
                .statut(document.getStatut())
                .currentVersion(document.getCurrentVersion())
                .currentFileName(document.getCurrentFileName())
                .versions(document.getVersions().stream().map(v -> DocumentVersionResponse.builder()
                        .id(v.getId())
                        .versionNumber(v.getVersionNumber())
                        .fileName(v.getFileName())
                        .uploadedAt(v.getUploadedAt())
                        .build()).toList())
                .build();
    }
}
