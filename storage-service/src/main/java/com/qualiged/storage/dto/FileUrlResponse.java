package com.qualiged.storage.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class FileUrlResponse {
    private final String objectName;
    private final String url;
    private final int expirySeconds;
}
