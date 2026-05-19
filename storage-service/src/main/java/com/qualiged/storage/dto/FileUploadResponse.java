package com.qualiged.storage.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class FileUploadResponse {
    private final String objectName;
    private final String originalFilename;
    private final String contentType;
    private final long size;
    private final String bucket;
}
