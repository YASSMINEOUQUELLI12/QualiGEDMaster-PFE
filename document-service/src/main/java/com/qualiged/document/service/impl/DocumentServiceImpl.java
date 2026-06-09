package com.qualiged.document.service.impl;

import com.qualiged.document.client.StorageServiceClient;
import com.qualiged.document.dto.DocumentCreateRequest;
import com.qualiged.document.dto.DocumentResponse;
import com.qualiged.document.dto.DocumentSearchResponse;
import com.qualiged.document.dto.DocumentStatusUpdateRequest;
import com.qualiged.document.dto.DocumentUpdateRequest;
import com.qualiged.document.dto.DocumentVersionResponse;
import com.qualiged.document.entity.Document;
import com.qualiged.document.entity.DocumentStatus;
import com.qualiged.document.entity.DocumentVersion;
import com.qualiged.document.entity.VersionOrigin;
import com.qualiged.document.exception.NotFoundException;
import com.qualiged.document.repository.DocumentRepository;
import com.qualiged.document.repository.DocumentSearchPage;
import com.qualiged.document.service.DocumentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.PathResource;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Locale;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional
public class DocumentServiceImpl implements DocumentService {

    private final DocumentRepository documentRepository;
    private final StorageServiceClient storageServiceClient;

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
    public DocumentSearchResponse getDocuments(Long userId, String role, String title, String type, String author, DocumentStatus status, LocalDate fromDate, LocalDate toDate, int page, int size, boolean archived, boolean deleted, String sort, String direction) {
        Pageable pageable = buildPageable(page, size, sort, direction, StringUtils.hasText(title));
        DocumentStatus effectiveStatus = archived ? DocumentStatus.ARCHIVE : status;
        LocalDateTime fromDateTime = fromDate != null ? fromDate.atStartOfDay() : null;
        LocalDateTime toDateTime = toDate != null ? toDate.atTime(LocalTime.MAX) : null;
        String normalizedTitle = normalize(title);
        String normalizedType = normalize(type);
        String normalizedAuthor = normalize(author);
        DocumentSearchPage searchPage = isAdminRole(role)
                ? documentRepository.searchAll(
                        normalizedTitle,
                        normalizedType,
                        normalizedAuthor,
                        effectiveStatus,
                        fromDateTime,
                        toDateTime,
                        deleted,
                        pageable)
                : documentRepository.searchAccessible(
                        userId,
                        normalizedTitle,
                        normalizedType,
                        normalizedAuthor,
                        effectiveStatus,
                        fromDateTime,
                        toDateTime,
                        deleted,
                        pageable);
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
    public void deleteDocument(Long userId, String role, Long id) {
        softDeleteDocument(userId, role, id);
    }

    @Override
    public DocumentResponse uploadDocument(Long userId, Long id, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Le fichier est obligatoire");
        }

        Document document = getOwnedDocument(userId, id);
        int nextVersion = document.getCurrentVersion() + 1;
        String fileName = StringUtils.hasText(file.getOriginalFilename()) ? file.getOriginalFilename() : "document";
        String storedPath = persistMultipartFile(userId, id, nextVersion, file, fileName);

        DocumentVersion version = DocumentVersion.builder()
                .document(document)
                .versionNumber(nextVersion)
                .fileName(fileName)
                .author(document.getAuthor())
                .storedPath(storedPath)
                .uploadedAt(LocalDateTime.now())
                .versionOrigin(nextVersion == 1 ? VersionOrigin.INITIAL : VersionOrigin.REPLACEMENT)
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
    public DocumentResponse registerConvertedDocument(Long userId, Long sourceDocumentId, MultipartFile file, String targetFormat) {
        log.info("[Conversion] register-converted — début userId={}, sourceDocumentId={}, targetFormat={}",
                userId, sourceDocumentId, targetFormat);

        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Le fichier converti est vide — la conversion n'a produit aucun contenu");
        }
        if (!StringUtils.hasText(targetFormat)) {
            throw new IllegalArgumentException("Le format cible est obligatoire");
        }

        String normalizedTarget = targetFormat.trim().toUpperCase(Locale.ROOT);
        Document document = getOwnedDocument(userId, sourceDocumentId);
        int sourceVersionNumber = document.getCurrentVersion() != null ? document.getCurrentVersion() : 0;
        if (sourceVersionNumber <= 0) {
            throw new IllegalArgumentException(
                    "Aucune version source sur ce document — uploadez d'abord un fichier avant de convertir");
        }

        log.info("[Conversion] register-converted — document source id={}, version courante={}, fichier source={}",
                document.getId(), sourceVersionNumber, document.getCurrentFileName());

        int nextVersion = sourceVersionNumber + 1;
        String fileName = StringUtils.hasText(file.getOriginalFilename())
                ? file.getOriginalFilename()
                : suggestConvertedFileName(document, normalizedTarget);

        log.info("[Conversion] register-converted — enregistrement version {} sous le nom « {} » ({} octets)",
                nextVersion, fileName, file.getSize());

        String storedPath;
        try {
            storedPath = persistMultipartFile(userId, sourceDocumentId, nextVersion, file, fileName);
        } catch (RuntimeException e) {
            log.error("[Conversion] register-converted — échec stockage fichier converti: {}", e.getMessage(), e);
            throw e;
        }

        DocumentVersion version = DocumentVersion.builder()
                .document(document)
                .versionNumber(nextVersion)
                .fileName(fileName)
                .author(document.getAuthor())
                .storedPath(storedPath)
                .uploadedAt(LocalDateTime.now())
                .versionOrigin(VersionOrigin.CONVERSION)
                .conversionTargetFormat(normalizedTarget)
                .derivedFromVersionNumber(sourceVersionNumber)
                .build();

        document.getVersions().add(version);
        document.setCurrentVersion(nextVersion);
        document.setCurrentFileName(fileName);
        document.setCurrentStoredPath(storedPath);
        document.setConversionTargetFormat(normalizedTarget);

        Document saved = documentRepository.save(document);
        log.info("[Conversion] register-converted — succès docId={}, nouvelle version={}, storedPath={}",
                saved.getId(), nextVersion, storedPath);
        return toResponse(saved);
    }

    @Override
    @Transactional(readOnly = true)
    public Resource downloadCurrentDocument(Long userId, Long id) {
        Document document = getOwnedDocument(userId, id);
        log.info("[Conversion] download — document id={}, version={}, path={}",
                id, document.getCurrentVersion(), document.getCurrentStoredPath());
        return loadStoredResource(document.getCurrentStoredPath(), document.getCurrentFileName());
    }

    @Override
    @Transactional(readOnly = true)
    public Resource downloadVersion(Long userId, Long id, Long versionId) {
        Document document = getOwnedDocument(userId, id);
        DocumentVersion version = document.getVersions().stream()
                .filter(v -> versionId.equals(v.getId()))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Version introuvable"));
        log.debug("[Conversion] download-version — document id={}, versionId={}, path={}",
                id, versionId, version.getStoredPath());
        return loadStoredResource(version.getStoredPath(), version.getFileName());
    }

    @Override
    public DocumentResponse restoreVersionAsCurrent(Long userId, Long id, Long versionId) {
        Document document = getOwnedDocument(userId, id);
        DocumentVersion sourceVersion = document.getVersions().stream()
                .filter(v -> versionId.equals(v.getId()))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Version introuvable"));

        int currentVersionNumber = document.getCurrentVersion() != null ? document.getCurrentVersion() : 0;
        if (sourceVersion.getVersionNumber().equals(currentVersionNumber)) {
            throw new IllegalArgumentException("Cette version est déjà la version courante");
        }

        Resource resource = loadStoredResource(sourceVersion.getStoredPath(), sourceVersion.getFileName());
        byte[] bytes = readResourceBytes(resource);
        int nextVersion = currentVersionNumber + 1;
        String storedPath = persistBytes(userId, id, nextVersion, bytes, sourceVersion.getFileName());

        DocumentVersion restoredVersion = DocumentVersion.builder()
                .document(document)
                .versionNumber(nextVersion)
                .fileName(sourceVersion.getFileName())
                .author(document.getAuthor())
                .storedPath(storedPath)
                .uploadedAt(LocalDateTime.now())
                .versionOrigin(VersionOrigin.RESTORED)
                .derivedFromVersionNumber(sourceVersion.getVersionNumber())
                .build();

        document.getVersions().add(restoredVersion);
        document.setCurrentVersion(nextVersion);
        document.setCurrentFileName(restoredVersion.getFileName());
        document.setCurrentStoredPath(storedPath);

        Document saved = documentRepository.save(document);
        log.info("[Version] restore-current — docId={}, from v{} → new v{}", id,
                sourceVersion.getVersionNumber(), nextVersion);
        return toResponse(saved);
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
    public void softDeleteDocument(Long userId, String role, Long id) {
        Document document = getAccessibleDocument(userId, role, id);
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

    private static boolean isAdminRole(String role) {
        return role != null && "ADMIN".equalsIgnoreCase(role.trim());
    }

    private Document getOwnedDocument(Long userId, Long id) {
        return documentRepository.findAccessibleById(id, userId)
                .orElseThrow(() -> new NotFoundException("Document non trouvé"));
    }

    private Document getAccessibleDocument(Long userId, String role, Long id) {
        if (isAdminRole(role)) {
            return documentRepository.findById(id)
                    .orElseThrow(() -> new NotFoundException("Document non trouvé"));
        }
        return getOwnedDocument(userId, id);
    }

    private byte[] readResourceBytes(Resource resource) {
        try {
            if (resource instanceof NamedByteArrayResource named) {
                return named.getByteArray();
            }
            if (resource instanceof ByteArrayResource byteResource) {
                return byteResource.getByteArray();
            }
            try (var in = resource.getInputStream()) {
                return in.readAllBytes();
            }
        } catch (IOException e) {
            throw new RuntimeException("Impossible de lire le fichier source pour la restauration", e);
        }
    }

    private String persistBytes(Long userId, Long documentId, Integer version, byte[] bytes, String fileName) {
        if (bytes == null || bytes.length == 0) {
            throw new IllegalArgumentException("Le fichier source est vide");
        }
        if (storageServiceClient.isEnabled()) {
            try {
                String objectName = storageServiceClient.uploadBytes(bytes, fileName);
                return StorageServiceClient.STORED_PATH_PREFIX + objectName;
            } catch (RuntimeException e) {
                log.warn("[Version] MinIO indisponible pour restauration, repli local: {}", e.getMessage());
            }
        }
        Path targetPath = buildTargetPath(userId, documentId, version, fileName);
        try {
            Files.write(targetPath, bytes, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("Erreur lors de l'enregistrement du fichier restauré", e);
        }
        return targetPath.toString();
    }

    private String persistMultipartFile(Long userId, Long documentId, Integer version, MultipartFile file, String fileName) {
        if (storageServiceClient.isEnabled()) {
            try {
                String objectName = storageServiceClient.upload(file);
                log.info("[Conversion] stockage MinIO — docId={}, version={}, objectName={}", documentId, version, objectName);
                return StorageServiceClient.STORED_PATH_PREFIX + objectName;
            } catch (RuntimeException e) {
                log.warn("[Conversion] MinIO indisponible, repli stockage local: {}", e.getMessage());
            }
        }
        Path targetPath = buildTargetPath(userId, documentId, version, fileName);
        storeFile(file, targetPath);
        log.info("[Conversion] stockage local — docId={}, version={}, path={}", documentId, version, targetPath);
        return targetPath.toString();
    }

    private Resource loadStoredResource(String storedPath, String fileName) {
        if (!StringUtils.hasText(storedPath)) {
            throw new NotFoundException("Aucun fichier n'est associé à ce document");
        }
        if (storedPath.startsWith(StorageServiceClient.STORED_PATH_PREFIX)) {
            String objectName = storedPath.substring(StorageServiceClient.STORED_PATH_PREFIX.length());
            try {
                Resource resource = storageServiceClient.download(objectName);
                if (resource instanceof ByteArrayResource byteResource) {
                    return new NamedByteArrayResource(byteResource.getByteArray(), fileName);
                }
                return resource;
            } catch (RuntimeException e) {
                log.error("[Conversion] download MinIO échoué pour objectName={}: {}", objectName, e.getMessage());
                throw new NotFoundException("Fichier introuvable dans le stockage MinIO: " + e.getMessage());
            }
        }
        PathResource resource = new PathResource(Paths.get(storedPath));
        if (!resource.exists() || !resource.isReadable()) {
            throw new NotFoundException("Fichier introuvable sur le disque: " + storedPath);
        }
        return resource;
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
            throw new RuntimeException("Erreur lors de l'enregistrement du fichier: " + e.getMessage(), e);
        }
    }

    private void deletePhysicalFile(String storedPath) {
        if (!StringUtils.hasText(storedPath)) {
            return;
        }
        if (storedPath.startsWith(StorageServiceClient.STORED_PATH_PREFIX)) {
            storageServiceClient.delete(storedPath.substring(StorageServiceClient.STORED_PATH_PREFIX.length()));
            return;
        }
        try {
            Files.deleteIfExists(Paths.get(storedPath));
        } catch (IOException ignored) {
            // Suppression logique prioritaire; fichier physique best effort.
        }
    }

    private static String suggestConvertedFileName(Document document, String targetFormat) {
        String base = document.getCurrentFileName();
        if (StringUtils.hasText(base)) {
            int i = base.lastIndexOf('.');
            if (i > 0) {
                base = base.substring(0, i);
            }
        } else if (StringUtils.hasText(document.getTitle())) {
            base = document.getTitle().replaceAll("[^a-zA-Z0-9._\\-]", "_");
        } else {
            base = "document";
        }
        return base + "." + targetFormat.toLowerCase(Locale.ROOT);
    }

    private DocumentResponse toResponse(Document document) {
        return toResponse(document, null);
    }

    private DocumentResponse toResponse(Document document, Double relevanceScore) {
        String storedPath = document.getCurrentStoredPath();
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
                .storageObjectKey(extractStorageObjectKey(storedPath))
                .validationComment(document.getValidationComment())
                .validationDate(document.getValidationDate())
                .deleted(document.isDeleted())
                .sourceDocumentId(document.getSourceDocumentId())
                .conversionTargetFormat(document.getConversionTargetFormat())
                .relevanceScore(relevanceScore)
                .versions(document.getVersions().stream().map(v -> DocumentVersionResponse.builder()
                        .id(v.getId())
                        .versionNumber(v.getVersionNumber())
                        .fileName(v.getFileName())
                        .author(v.getAuthor())
                        .uploadedAt(v.getUploadedAt())
                        .versionOrigin(v.getVersionOrigin())
                        .conversionTargetFormat(v.getConversionTargetFormat())
                        .derivedFromVersionNumber(v.getDerivedFromVersionNumber())
                        .build()).toList())
                .build();
    }

    private static String extractStorageObjectKey(String storedPath) {
        if (!StringUtils.hasText(storedPath) || !storedPath.startsWith(StorageServiceClient.STORED_PATH_PREFIX)) {
            return null;
        }
        return storedPath.substring(StorageServiceClient.STORED_PATH_PREFIX.length());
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

    /** Resource avec nom de fichier pour Content-Disposition. */
    private static final class NamedByteArrayResource extends ByteArrayResource {
        private final String filename;

        private NamedByteArrayResource(byte[] byteArray, String filename) {
            super(byteArray);
            this.filename = filename;
        }

        @Override
        public String getFilename() {
            return filename;
        }
    }
}
