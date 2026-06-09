package com.qualiged.document.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "storage.service")
public class StorageServiceProperties {

    /** When true, fichiers envoyés à storage-service (MinIO). */
    private boolean enabled = true;

    private String url = "http://localhost:8090";
}
