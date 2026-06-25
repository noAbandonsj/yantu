package com.yantu.service.impl;

import com.yantu.config.AppConfig;
import com.yantu.dto.UploadedFile;
import com.yantu.exception.NotFoundException;
import com.yantu.service.WrongQuestionImageStorage;
import com.yantu.util.FileUtil;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

public class LocalWrongQuestionImageStorage implements WrongQuestionImageStorage {
    private static final String IMAGE_DIR = "wrong-images";
    private static final Map<String, String> CONTENT_TYPES = Map.of(
            "jpg", "image/jpeg",
            "jpeg", "image/jpeg",
            "png", "image/png",
            "webp", "image/webp");

    private final Path uploadRoot;
    private final Path imageRoot;

    public LocalWrongQuestionImageStorage(AppConfig appConfig) {
        this.uploadRoot = Path.of(appConfig.getRequired("upload.root")).toAbsolutePath().normalize();
        this.imageRoot = uploadRoot.resolve(IMAGE_DIR).normalize();
        if (!FileUtil.isInsideRoot(uploadRoot, imageRoot)) {
            throw new IllegalStateException("图片目录不在上传根目录内");
        }
    }

    @Override
    public String save(UploadedFile image) {
        try {
            Files.createDirectories(imageRoot);
            String storedName = FileUtil.uuidFilename(image.getOriginalName());
            Path target = imageRoot.resolve(storedName).normalize();
            if (!FileUtil.isInsideRoot(uploadRoot, target)) {
                throw new IllegalStateException("图片保存路径不合法");
            }
            Files.write(target, image.getContent());
            return IMAGE_DIR + "/" + storedName;
        } catch (IOException e) {
            throw new RuntimeException("保存错题图片失败", e);
        }
    }

    @Override
    public void delete(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            return;
        }
        try {
            Files.deleteIfExists(resolve(relativePath));
        } catch (IOException e) {
            throw new RuntimeException("删除错题图片失败", e);
        }
    }

    @Override
    public byte[] read(String relativePath) {
        try {
            Path path = resolve(relativePath);
            if (!Files.isRegularFile(path)) {
                throw new NotFoundException("错题图片不存在");
            }
            return Files.readAllBytes(path);
        } catch (IOException e) {
            throw new RuntimeException("读取错题图片失败", e);
        }
    }

    @Override
    public String contentType(String relativePath) {
        return CONTENT_TYPES.getOrDefault(FileUtil.extensionOf(relativePath), "application/octet-stream");
    }

    private Path resolve(String relativePath) {
        Path target = uploadRoot.resolve(relativePath).normalize();
        if (!FileUtil.isInsideRoot(uploadRoot, target)) {
            throw new NotFoundException("错题图片不存在");
        }
        return target;
    }
}
