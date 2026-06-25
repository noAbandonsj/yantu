package com.yantu.service.impl;

import com.yantu.config.AppConfig;
import com.yantu.dto.UploadedFile;
import com.yantu.exception.NotFoundException;
import com.yantu.service.ResourceFileStorage;
import com.yantu.util.DateTimeUtil;
import com.yantu.util.FileUtil;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Map;

public class LocalResourceFileStorage implements ResourceFileStorage {
    private static final String RESOURCE_DIR = "resources";
    private static final String TEMP_DIR = "resource-temp";
    private static final Map<String, String> CONTENT_TYPES = Map.ofEntries(
            Map.entry("pdf", "application/pdf"),
            Map.entry("doc", "application/msword"),
            Map.entry("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            Map.entry("ppt", "application/vnd.ms-powerpoint"),
            Map.entry("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
            Map.entry("xls", "application/vnd.ms-excel"),
            Map.entry("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
            Map.entry("zip", "application/zip"));

    private final Path uploadRoot;

    public LocalResourceFileStorage(AppConfig appConfig) {
        this(Path.of(appConfig.getRequired("upload.root")));
    }

    public LocalResourceFileStorage(Path uploadRoot) {
        this.uploadRoot = uploadRoot.toAbsolutePath().normalize();
    }

    @Override
    public StoredResource saveTemporary(UploadedFile file) {
        try {
            Files.createDirectories(uploadRoot.resolve(TEMP_DIR));
            String storedName = FileUtil.uuidFilename(file.getOriginalName());
            LocalDate today = DateTimeUtil.today();
            String finalRelativePath = RESOURCE_DIR + "/" + today.getYear() + "/"
                    + String.format("%02d", today.getMonthValue()) + "/" + storedName;
            String tempRelativePath = TEMP_DIR + "/" + storedName;
            Path tempPath = resolveInsideRoot(tempRelativePath);
            Files.write(tempPath, file.getContent());
            return new StoredResource(storedName, finalRelativePath, tempRelativePath);
        } catch (IOException e) {
            throw new RuntimeException("保存资料临时文件失败", e);
        }
    }

    @Override
    public void moveToFinal(StoredResource storedResource) {
        try {
            Path tempPath = resolveInsideRoot(storedResource.getTemporaryPath());
            Path finalPath = resolveInsideRoot(storedResource.getRelativePath());
            Files.createDirectories(finalPath.getParent());
            Files.move(tempPath, finalPath, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            throw new RuntimeException("移动资料文件失败", e);
        }
    }

    @Override
    public void deleteTemporary(StoredResource storedResource) {
        if (storedResource != null) {
            deleteResolved(storedResource.getTemporaryPath());
        }
    }

    @Override
    public void deleteFinal(StoredResource storedResource) {
        if (storedResource != null) {
            deleteResolved(storedResource.getRelativePath());
        }
    }

    @Override
    public void delete(String relativePath) {
        if (relativePath != null && !relativePath.isBlank()) {
            deleteResolved(relativePath);
        }
    }

    @Override
    public byte[] read(String relativePath) {
        try {
            Path path = resolveInsideRoot(relativePath);
            if (!Files.isRegularFile(path)) {
                throw new NotFoundException("资料文件不存在");
            }
            return Files.readAllBytes(path);
        } catch (IOException e) {
            throw new RuntimeException("读取资料文件失败", e);
        }
    }

    @Override
    public String contentType(String fileType) {
        return CONTENT_TYPES.getOrDefault(fileType, "application/octet-stream");
    }

    private void deleteResolved(String relativePath) {
        try {
            Files.deleteIfExists(resolveInsideRoot(relativePath));
        } catch (IOException e) {
            throw new RuntimeException("删除资料文件失败", e);
        }
    }

    private Path resolveInsideRoot(String relativePath) {
        Path path = uploadRoot.resolve(relativePath).normalize();
        if (!FileUtil.isInsideRoot(uploadRoot, path)) {
            throw new NotFoundException("资料文件不存在");
        }
        return path;
    }
}
