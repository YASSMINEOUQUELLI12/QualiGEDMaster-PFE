package com.qualiged.document.client;

import com.qualiged.document.client.dto.StorageUploadResponse;
import com.qualiged.document.config.StorageServiceProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;

import java.io.IOException;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.multipart.MultipartFile;

@Component
@Slf4j
public class StorageServiceClient {

    public static final String STORED_PATH_PREFIX = "minio:";

    private final StorageServiceProperties properties;
    private final RestClient restClient;

    public StorageServiceClient(StorageServiceProperties properties) {
        this.properties = properties;
        this.restClient = RestClient.builder()
                .baseUrl(trimTrailingSlash(properties.getUrl()))
                .build();
    }

    public boolean isEnabled() {
        return properties.isEnabled();
    }

    public String upload(MultipartFile file) {
        if (!isEnabled()) {
            throw new IllegalStateException("storage.service.enabled=false");
        }
        String filename = StringUtils.hasText(file.getOriginalFilename()) ? file.getOriginalFilename() : "document";
        MediaType contentType = resolveUploadContentType(file, filename);
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new RuntimeException("Impossible de lire le fichier à envoyer vers MinIO", e);
        }
        if (bytes.length == 0) {
            throw new IllegalArgumentException("Le fichier image/document est vide");
        }
        ByteArrayResource resource = new ByteArrayResource(bytes) {
            @Override
            public String getFilename() {
                return filename;
            }
        };
        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentDisposition(
                ContentDisposition.formData().name("file").filename(filename).build());
        partHeaders.setContentType(contentType);
        HttpEntity<Resource> filePart = new HttpEntity<>(resource, partHeaders);
        MultiValueMap<String, Object> multipartBody = new LinkedMultiValueMap<>();
        multipartBody.add("file", filePart);

        try {
            StorageUploadResponse response = restClient.post()
                    .uri("/storage/upload")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(multipartBody)
                    .retrieve()
                    .body(StorageUploadResponse.class);
            if (response == null || !StringUtils.hasText(response.getObjectName())) {
                throw new RestClientException("Réponse storage-service vide ou sans objectName");
            }
            log.info("Fichier enregistré dans MinIO : objectName={}", response.getObjectName());
            return response.getObjectName();
        } catch (RestClientException e) {
            throw new RuntimeException("Échec de l'upload vers storage-service (MinIO)", e);
        }
    }

    public String uploadBytes(byte[] bytes, String filename) {
        if (!isEnabled()) {
            throw new IllegalStateException("storage.service.enabled=false");
        }
        String safeName = StringUtils.hasText(filename) ? filename : "document";
        MediaType contentType = resolveUploadContentType(null, safeName);
        ByteArrayResource resource = new ByteArrayResource(bytes) {
            @Override
            public String getFilename() {
                return safeName;
            }
        };
        HttpHeaders partHeaders = new HttpHeaders();
        partHeaders.setContentDisposition(
                ContentDisposition.formData().name("file").filename(safeName).build());
        partHeaders.setContentType(contentType);
        HttpEntity<Resource> filePart = new HttpEntity<>(resource, partHeaders);
        MultiValueMap<String, Object> multipartBody = new LinkedMultiValueMap<>();
        multipartBody.add("file", filePart);
        try {
            StorageUploadResponse response = restClient.post()
                    .uri("/storage/upload")
                    .contentType(MediaType.MULTIPART_FORM_DATA)
                    .body(multipartBody)
                    .retrieve()
                    .body(StorageUploadResponse.class);
            if (response == null || !StringUtils.hasText(response.getObjectName())) {
                throw new RestClientException("Réponse storage-service vide ou sans objectName");
            }
            return response.getObjectName();
        } catch (RestClientException e) {
            throw new RuntimeException("Échec de l'upload vers storage-service (MinIO)", e);
        }
    }

    public Resource download(String objectName) {
        try {
            byte[] bytes = restClient.get()
                    .uri(uriBuilder -> uriBuilder
                            .path("/storage/download")
                            .queryParam("key", objectName)
                            .build())
                    .retrieve()
                    .body(byte[].class);
            if (bytes == null || bytes.length == 0) {
                throw new RestClientException("Corps de réponse vide");
            }
            return new ByteArrayResource(bytes);
        } catch (RestClientException e) {
            throw new RuntimeException("Échec du téléchargement depuis storage-service", e);
        }
    }

    public void delete(String objectName) {
        try {
            restClient.delete()
                    .uri(uriBuilder -> uriBuilder
                            .path("/storage/file")
                            .queryParam("key", objectName)
                            .build())
                    .retrieve()
                    .toBodilessEntity();
            log.info("Objet MinIO supprimé : {}", objectName);
        } catch (RestClientException e) {
            log.warn("Suppression MinIO ignorée pour {} : {}", objectName, e.getMessage());
        }
    }

    private static MediaType resolveUploadContentType(MultipartFile file, String filename) {
        if (file != null && StringUtils.hasText(file.getContentType())) {
            try {
                return MediaType.parseMediaType(file.getContentType());
            } catch (Exception ignored) {
                // fallback sur l'extension
            }
        }
        String lower = filename.toLowerCase();
        if (lower.endsWith(".png")) {
            return MediaType.IMAGE_PNG;
        }
        if (lower.endsWith(".jpg") || lower.endsWith(".jpeg")) {
            return MediaType.IMAGE_JPEG;
        }
        if (lower.endsWith(".pdf")) {
            return MediaType.APPLICATION_PDF;
        }
        return MediaType.APPLICATION_OCTET_STREAM;
    }

    private static String trimTrailingSlash(String url) {
        if (!StringUtils.hasText(url)) {
            return "http://localhost:8090";
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
