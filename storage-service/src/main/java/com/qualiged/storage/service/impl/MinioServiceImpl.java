package com.qualiged.storage.service.impl;

import com.qualiged.storage.config.MinioProperties;
import com.qualiged.storage.dto.FileInfoResponse;
import com.qualiged.storage.dto.FileUploadResponse;
import com.qualiged.storage.dto.FileUrlResponse;
import com.qualiged.storage.dto.StorageStatsResponse;
import com.qualiged.storage.exception.NotFoundException;
import com.qualiged.storage.exception.StorageException;
import com.qualiged.storage.service.MinioService;
import io.minio.GetObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.ListObjectsArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.Result;
import io.minio.StatObjectArgs;
import io.minio.http.Method;
import io.minio.messages.Item;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class MinioServiceImpl implements MinioService {

    private final MinioClient minioClient;
    private final MinioProperties properties;

    @Override
    public FileUploadResponse uploadFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Le fichier est obligatoire");
        }
        String originalName = StringUtils.hasText(file.getOriginalFilename())
                ? file.getOriginalFilename()
                : "file";
        String objectName = buildObjectName(originalName);
        String contentType = StringUtils.hasText(file.getContentType())
                ? file.getContentType()
                : MediaType.APPLICATION_OCTET_STREAM_VALUE;

        try {
            byte[] payload = file.getBytes();
            if (payload.length == 0) {
                throw new IllegalArgumentException("Le fichier est vide");
            }
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(properties.getBucketName())
                            .object(objectName)
                            .stream(new java.io.ByteArrayInputStream(payload), payload.length, -1)
                            .contentType(contentType)
                            .build()
            );
        } catch (IllegalArgumentException e) {
            throw e;
        } catch (Exception e) {
            throw new StorageException("Échec de l'upload vers MinIO", e);
        }

        return FileUploadResponse.builder()
                .objectName(objectName)
                .originalFilename(originalName)
                .contentType(contentType)
                .size(file.getSize())
                .bucket(properties.getBucketName())
                .build();
    }

    @Override
    public InputStream downloadFile(String objectName) {
        String key = normalizeObjectName(objectName);
        ensureExists(key);
        try {
            return minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(properties.getBucketName())
                            .object(key)
                            .build()
            );
        } catch (NotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new StorageException("Échec du téléchargement depuis MinIO", e);
        }
    }

    @Override
    public String resolveContentType(String objectName) {
        String key = normalizeObjectName(objectName);
        try {
            return minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(properties.getBucketName())
                            .object(key)
                            .build()
            ).contentType();
        } catch (Exception e) {
            return MediaType.APPLICATION_OCTET_STREAM_VALUE;
        }
    }

    @Override
    public void deleteFile(String objectName) {
        String key = normalizeObjectName(objectName);
        ensureExists(key);
        try {
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(properties.getBucketName())
                            .object(key)
                            .build()
            );
        } catch (NotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new StorageException("Échec de la suppression dans MinIO", e);
        }
    }

    @Override
    public StorageStatsResponse getStats() {
        List<FileInfoResponse> files = listFiles();
        long usedBytes = files.stream().mapToLong(FileInfoResponse::getSize).sum();
        return StorageStatsResponse.builder()
                .bucket(properties.getBucketName())
                .usedBytes(usedBytes)
                .totalBytes(0L)
                .freeBytes(0L)
                .usedPercent(0.0)
                .objectCount(files.size())
                .capacityFromServer(false)
                .build();
    }

    @Override
    public List<FileInfoResponse> listFiles() {
        List<FileInfoResponse> files = new ArrayList<>();
        try {
            Iterable<Result<Item>> results = minioClient.listObjects(
                    ListObjectsArgs.builder()
                            .bucket(properties.getBucketName())
                            .recursive(true)
                            .build()
            );
            for (Result<Item> result : results) {
                Item item = result.get();
                if (item.isDir()) {
                    continue;
                }
                Instant lastModified = item.lastModified() != null
                        ? item.lastModified().toInstant()
                        : null;
                files.add(FileInfoResponse.builder()
                        .objectName(item.objectName())
                        .size(item.size())
                        .lastModified(lastModified)
                        .build());
            }
        } catch (Exception e) {
            throw new StorageException("Échec du listage des fichiers MinIO", e);
        }
        return files;
    }

    @Override
    public FileUrlResponse getFileUrl(String objectName) {
        String key = normalizeObjectName(objectName);
        ensureExists(key);
        try {
            String url = minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .method(Method.GET)
                            .bucket(properties.getBucketName())
                            .object(key)
                            .expiry(properties.getPresignedUrlExpirySeconds())
                            .build()
            );
            return FileUrlResponse.builder()
                    .objectName(key)
                    .url(url)
                    .expirySeconds(properties.getPresignedUrlExpirySeconds())
                    .build();
        } catch (NotFoundException e) {
            throw e;
        } catch (Exception e) {
            throw new StorageException("Échec de la génération de l'URL présignée", e);
        }
    }

    @Override
    public boolean exists(String objectName) {
        String key = normalizeObjectName(objectName);
        try {
            minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(properties.getBucketName())
                            .object(key)
                            .build()
            );
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private void ensureExists(String objectName) {
        if (!exists(objectName)) {
            throw new NotFoundException("Fichier introuvable : " + objectName);
        }
    }

    private static String buildObjectName(String originalFilename) {
        String safe = originalFilename.replace("\\", "/");
        int slash = safe.lastIndexOf('/');
        if (slash >= 0) {
            safe = safe.substring(slash + 1);
        }
        safe = safe.replaceAll("[^a-zA-Z0-9._-]", "_");
        if (!StringUtils.hasText(safe)) {
            safe = "file";
        }
        return "documents/" + UUID.randomUUID() + "_" + safe;
    }

    private static String normalizeObjectName(String objectName) {
        if (!StringUtils.hasText(objectName)) {
            throw new IllegalArgumentException("Le nom d'objet est obligatoire");
        }
        return objectName.trim();
    }
}
