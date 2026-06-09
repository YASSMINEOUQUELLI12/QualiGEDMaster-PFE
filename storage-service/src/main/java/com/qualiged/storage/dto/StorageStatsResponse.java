package com.qualiged.storage.dto;

import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
public class StorageStatsResponse {
    private final String bucket;
    private final long usedBytes;
    private final long totalBytes;
    private final long freeBytes;
    private final double usedPercent;
    private final int objectCount;
    private final boolean capacityFromServer;
}
