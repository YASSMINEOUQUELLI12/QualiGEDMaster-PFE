package com.qualiged.storage.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class FileListResponse {
    private final String bucket;
    private final int count;
    private final List<FileInfoResponse> files;
}
