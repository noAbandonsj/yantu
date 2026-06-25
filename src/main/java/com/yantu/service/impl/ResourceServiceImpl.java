package com.yantu.service.impl;

import com.yantu.config.AppConfig;
import com.yantu.dao.ResourceFileDao;
import com.yantu.dao.impl.ResourceFileDaoImpl;
import com.yantu.dto.PageResult;
import com.yantu.dto.UploadedFile;
import com.yantu.entity.ResourceFile;
import com.yantu.exception.ForbiddenException;
import com.yantu.exception.NotFoundException;
import com.yantu.exception.ValidationException;
import com.yantu.service.ResourceDownload;
import com.yantu.service.ResourceFileStorage;
import com.yantu.service.ResourceService;
import com.yantu.tx.JdbcTransactionExecutor;
import com.yantu.tx.TransactionExecutor;
import com.yantu.util.FileUtil;
import com.yantu.util.ValidationUtil;
import java.util.Map;
import java.util.Set;

public class ResourceServiceImpl implements ResourceService {
    private static final Set<String> ALLOWED_EXTENSIONS =
            Set.of("pdf", "doc", "docx", "ppt", "pptx", "xls", "xlsx", "zip");
    private static final Set<String> RESOURCE_STATUSES = Set.of("PENDING", "APPROVED", "REJECTED", "OFFLINE");
    private static final Map<String, Set<String>> ALLOWED_MIME_TYPES = Map.ofEntries(
            Map.entry("pdf", Set.of("application/pdf")),
            Map.entry("doc", Set.of("application/msword", "application/octet-stream")),
            Map.entry("docx", Set.of("application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                    "application/octet-stream")),
            Map.entry("ppt", Set.of("application/vnd.ms-powerpoint", "application/octet-stream")),
            Map.entry("pptx", Set.of("application/vnd.openxmlformats-officedocument.presentationml.presentation",
                    "application/octet-stream")),
            Map.entry("xls", Set.of("application/vnd.ms-excel", "application/octet-stream")),
            Map.entry("xlsx", Set.of("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    "application/octet-stream")),
            Map.entry("zip", Set.of("application/zip", "application/x-zip-compressed", "application/octet-stream")));

    private final ResourceFileDao resourceFileDao;
    private final ResourceFileStorage storage;
    private final long maxResourceBytes;
    private final TransactionExecutor transactionExecutor;

    public ResourceServiceImpl() {
        this(AppConfig.load());
    }

    public ResourceServiceImpl(AppConfig appConfig) {
        this(new ResourceFileDaoImpl(),
                new LocalResourceFileStorage(appConfig),
                appConfig.getLong("upload.resource.maxBytes", 20 * 1024 * 1024L),
                new JdbcTransactionExecutor());
    }

    public ResourceServiceImpl(
            ResourceFileDao resourceFileDao,
            ResourceFileStorage storage,
            long maxResourceBytes,
            TransactionExecutor transactionExecutor) {
        this.resourceFileDao = resourceFileDao;
        this.storage = storage;
        this.maxResourceBytes = maxResourceBytes;
        this.transactionExecutor = transactionExecutor;
    }

    @Override
    public PageResult<ResourceFile> listApprovedResources(int page, int size, String keyword, String fileType) {
        validateOptionalFileType(fileType);
        return resourceFileDao.findApprovedPage(page, size, keyword, normalizeOptional(fileType));
    }

    @Override
    public PageResult<ResourceFile> listMyResources(Long userId, int page, int size, String status) {
        validateOptionalStatus(status);
        return resourceFileDao.findByUploader(userId, page, size, normalizeOptional(status));
    }

    @Override
    public long uploadResource(Long userId, String title, String description, UploadedFile file) {
        validateUpload(title, description, file);
        ResourceFileStorage.StoredResource storedResource = null;
        try {
            storedResource = storage.saveTemporary(file);
            ResourceFileStorage.StoredResource finalStoredResource = storedResource;
            String fileType = FileUtil.extensionOf(file.getOriginalName());
            return transactionExecutor.execute(conn -> {
                ResourceFile resourceFile = new ResourceFile();
                resourceFile.setTitle(title.trim());
                resourceFile.setDescription(blankToNull(description));
                resourceFile.setOriginalName(file.getOriginalName());
                resourceFile.setStoredName(finalStoredResource.getStoredName());
                resourceFile.setFilePath(finalStoredResource.getRelativePath());
                resourceFile.setFileSize(file.getSize());
                resourceFile.setFileType(fileType);
                resourceFile.setUploadUserId(userId);
                resourceFile.setStatus("PENDING");
                long id = resourceFileDao.insert(conn, resourceFile);
                storage.moveToFinal(finalStoredResource);
                return id;
            });
        } catch (RuntimeException e) {
            storage.deleteTemporary(storedResource);
            storage.deleteFinal(storedResource);
            throw e;
        }
    }

    @Override
    public ResourceDownload downloadResource(Long id, String loginUserRole) {
        ResourceFile resourceFile = resourceFileDao.findById(id);
        if (resourceFile == null) {
            throw new NotFoundException("资料不存在");
        }
        if (!"ADMIN".equals(loginUserRole) && !"APPROVED".equals(resourceFile.getStatus())) {
            throw new ForbiddenException("无权下载该资料");
        }
        byte[] content = storage.read(resourceFile.getFilePath());
        if (!resourceFileDao.incrementDownloadCount(id)) {
            throw new NotFoundException("资料不存在");
        }
        return new ResourceDownload(
                resourceFile.getOriginalName(),
                storage.contentType(resourceFile.getFileType()),
                content);
    }

    @Override
    public void deleteOwnResource(Long userId, Long id) {
        ResourceFile resourceFile = resourceFileDao.findByIdAndUploader(id, userId);
        if (resourceFile == null) {
            throw new NotFoundException("资料不存在");
        }
        if (!Set.of("PENDING", "REJECTED").contains(resourceFile.getStatus())) {
            throw new ForbiddenException("只能删除待审核或已拒绝的资料");
        }
        if (!resourceFileDao.deletePendingOrRejectedByIdAndUploader(id, userId)) {
            throw new NotFoundException("资料不存在");
        }
        storage.delete(resourceFile.getFilePath());
    }

    private void validateUpload(String title, String description, UploadedFile file) {
        ValidationUtil.validateRequiredLength(title, "资料标题", 1, 120);
        if (description != null && description.trim().length() > 500) {
            throw new ValidationException("资料描述不能超过 500 字");
        }
        if (file == null || file.isEmpty()) {
            throw new ValidationException("请选择资料文件");
        }
        String extension = FileUtil.extensionOf(file.getOriginalName());
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new ValidationException("资料格式不支持");
        }
        if (file.getSize() > maxResourceBytes) {
            throw new ValidationException("资料文件大小超过限制");
        }
        validateMimeType(extension, file.getContentType());
    }

    private void validateMimeType(String extension, String contentType) {
        if (contentType == null || contentType.isBlank()) {
            return;
        }
        String normalized = contentType.toLowerCase();
        Set<String> allowed = ALLOWED_MIME_TYPES.get(extension);
        if (allowed != null && !allowed.contains(normalized)) {
            throw new ValidationException("资料文件 MIME 类型不正确");
        }
    }

    private void validateOptionalFileType(String fileType) {
        if (fileType != null && !fileType.isBlank() && !ALLOWED_EXTENSIONS.contains(fileType.trim())) {
            throw new ValidationException("资料格式不支持");
        }
    }

    private void validateOptionalStatus(String status) {
        if (status != null && !status.isBlank() && !RESOURCE_STATUSES.contains(status.trim())) {
            throw new ValidationException("资料状态不正确");
        }
    }

    private String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
