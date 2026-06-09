package com.qualiged.storage.service;

import com.qualiged.storage.dto.FileInfoResponse;
import com.qualiged.storage.dto.FileUploadResponse;
import com.qualiged.storage.dto.StorageStatsResponse;
import com.qualiged.storage.dto.FileUrlResponse;
import org.springframework.web.multipart.MultipartFile;

import java.io.InputStream;
import java.util.List;

public interface MinioService {

    FileUploadResponse uploadFile(MultipartFile file);

    InputStream downloadFile(String objectName);

    String resolveContentType(String objectName);

    void deleteFile(String objectName);

    List<FileInfoResponse> listFiles();

    StorageStatsResponse getStats();

    FileUrlResponse getFileUrl(String objectName);

    boolean exists(String objectName);
}
