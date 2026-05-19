package com.qualiged.storage.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;

@Getter
@Builder
public class FileInfoResponse {
    private final String objectName;
    private final long size;
    private final Instant lastModified;
}
