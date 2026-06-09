package com.qualiged.document.client.dto;

import lombok.Data;

@Data
public class StorageUploadResponse {
    private String objectName;
    private String originalFilename;
    private String contentType;
    private long size;
    private String bucket;
}
