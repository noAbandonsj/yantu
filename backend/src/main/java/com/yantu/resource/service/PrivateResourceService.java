package com.yantu.resource.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yantu.common.api.PageResponse;
import com.yantu.common.exception.BusinessException;
import com.yantu.resource.dto.PrivateResourcePublishRequest;
import com.yantu.resource.dto.ResourceUploadRequest;
import com.yantu.resource.entity.PrivateResource;
import com.yantu.resource.entity.Resource;
import com.yantu.resource.mapper.PrivateResourceMapper;
import com.yantu.resource.mapper.ResourceMapper;
import com.yantu.resource.vo.PrivateResourceDownload;
import com.yantu.resource.vo.PrivateResourceResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.YearMonth;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class PrivateResourceService {
    private static final Set<String> RESOURCE_EXTENSIONS = Set.of("pdf", "doc", "docx", "ppt", "pptx", "xls", "xlsx", "zip", "md", "txt");

    private final PrivateResourceMapper privateMapper;
    private final ResourceMapper resourceMapper;
    private final Path uploadRoot;

    public PrivateResourceService(PrivateResourceMapper privateMapper,
                                  ResourceMapper resourceMapper,
                                  @Value("${yantu.upload.root}") String uploadRoot) {
        this.privateMapper = privateMapper;
        this.resourceMapper = resourceMapper;
        this.uploadRoot = Path.of(uploadRoot);
    }

    public PageResponse<PrivateResourceResponse> list(Long userId, int page, int size, String keyword, String category, String publishStatus) {
        LambdaQueryWrapper<PrivateResource> wrapper = new LambdaQueryWrapper<PrivateResource>()
                .eq(PrivateResource::getUserId, userId)
                .eq(StringUtils.hasText(category), PrivateResource::getCategory, category)
                .and(StringUtils.hasText(keyword), w -> w.like(PrivateResource::getTitle, keyword)
                        .or().like(PrivateResource::getDescription, keyword)
                        .or().like(PrivateResource::getOriginalName, keyword))
                .orderByDesc(PrivateResource::getCreatedAt)
                .orderByDesc(PrivateResource::getId);
        if (StringUtils.hasText(publishStatus)) {
            List<PrivateResourceResponse> filtered = privateMapper.selectList(wrapper)
                    .stream()
                    .map(this::toResponse)
                    .filter(response -> publishStatus.equals(response.publishStatus()))
                    .toList();
            int from = Math.min(Math.max(page - 1, 0) * size, filtered.size());
            int to = Math.min(from + size, filtered.size());
            return new PageResponse<>(filtered.subList(from, to), page, size, filtered.size());
        }
        Page<PrivateResource> result = privateMapper.selectPage(Page.of(page, size), wrapper);
        List<PrivateResourceResponse> records = result.getRecords().stream()
                .map(this::toResponse)
                .toList();
        return new PageResponse<>(records, result.getCurrent(), result.getSize(), result.getTotal());
    }

    @Transactional
    public PrivateResourceResponse upload(Long userId, ResourceUploadRequest request, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "请选择上传文件");
        }
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = extension(original);
        if (!RESOURCE_EXTENSIONS.contains(ext)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "资料类型不支持");
        }
        Path target = privateTarget(ext);
        try {
            Files.createDirectories(target.getParent());
            file.transferTo(target);
        } catch (IOException ex) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "资料保存失败");
        }
        PrivateResource resource = new PrivateResource();
        resource.setUserId(userId);
        resource.setTitle(request.title());
        resource.setCategory(request.category());
        resource.setDescription(request.description());
        resource.setOriginalName(original);
        resource.setStoragePath(uploadRoot.normalize().relativize(target).toString().replace('\\', '/'));
        resource.setFileSize(file.getSize());
        resource.setFileType(ext);
        try {
            privateMapper.insert(resource);
        } catch (RuntimeException ex) {
            deleteBestEffort(target);
            throw ex;
        }
        return toResponse(resource);
    }

    public PrivateResourceDownload download(Long userId, Long id) {
        PrivateResource resource = requireOwned(userId, id);
        Path target = resolveInsideRoot(resource.getStoragePath());
        return new PrivateResourceDownload(target, resource.getOriginalName());
    }

    @Transactional
    public void delete(Long userId, Long id) {
        PrivateResource resource = requireOwned(userId, id);
        Path target = resolveInsideRoot(resource.getStoragePath());
        privateMapper.deleteById(id);
        deleteBestEffort(target);
    }

    @Transactional
    public PrivateResourceResponse requestPublish(Long userId, Long id, PrivateResourcePublishRequest request) {
        PrivateResource privateResource = requireOwned(userId, id);
        Resource latest = latestPublicCopy(id);
        if (latest != null && Set.of("PENDING", "APPROVED").contains(latest.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "当前资料已有有效发布申请");
        }

        Path source = resolveInsideRoot(privateResource.getStoragePath());
        if (!Files.exists(source)) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "资料文件不存在");
        }
        Path target = publicTarget(privateResource.getFileType());
        try {
            Files.createDirectories(target.getParent());
            Files.copy(source, target);
        } catch (IOException ex) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "资料发布复制失败");
        }

        Resource publicResource = new Resource();
        publicResource.setTitle(request.title());
        publicResource.setCategory(request.category());
        publicResource.setDescription(request.description());
        publicResource.setOriginalName(privateResource.getOriginalName());
        publicResource.setStoragePath(uploadRoot.normalize().relativize(target).toString().replace('\\', '/'));
        publicResource.setFileSize(privateResource.getFileSize());
        publicResource.setFileType(privateResource.getFileType());
        publicResource.setUploaderId(userId);
        publicResource.setStatus("PENDING");
        publicResource.setDownloadCount(0);
        publicResource.setSourcePrivateResourceId(id);
        try {
            resourceMapper.insert(publicResource);
        } catch (RuntimeException ex) {
            deleteBestEffort(target);
            throw ex;
        }
        return toResponse(privateResource);
    }

    private PrivateResource requireOwned(Long userId, Long id) {
        PrivateResource resource = privateMapper.selectById(id);
        if (resource == null || !userId.equals(resource.getUserId())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "资料不存在");
        }
        return resource;
    }

    private Path privateTarget(String ext) {
        String month = YearMonth.now().toString().replace("-", "/");
        Path target = uploadRoot.resolve("private-resources").resolve(month).resolve(UUID.randomUUID() + "." + ext).normalize();
        if (!target.startsWith(uploadRoot.normalize())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "文件路径非法");
        }
        return target;
    }

    private Path publicTarget(String ext) {
        String month = YearMonth.now().toString().replace("-", "/");
        Path target = uploadRoot.resolve("resources").resolve(month).resolve(UUID.randomUUID() + "." + ext).normalize();
        if (!target.startsWith(uploadRoot.normalize())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "文件路径非法");
        }
        return target;
    }

    private Path resolveInsideRoot(String storagePath) {
        Path target = uploadRoot.resolve(storagePath).normalize();
        if (!target.startsWith(uploadRoot.normalize())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "文件路径非法");
        }
        return target;
    }

    private String extension(String original) {
        return original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase() : "";
    }

    private PrivateResourceResponse toResponse(PrivateResource resource) {
        Resource latest = latestPublicCopy(resource.getId());
        String publishStatus = latest == null ? "UNPUBLISHED" : latest.getStatus();
        String rejectReason = latest == null ? null : latest.getRejectReason();
        return new PrivateResourceResponse(resource.getId(), resource.getTitle(), resource.getCategory(), resource.getDescription(),
                resource.getOriginalName(), resource.getFileSize(), resource.getFileType(), publishStatus, rejectReason, resource.getCreatedAt());
    }

    private Resource latestPublicCopy(Long privateResourceId) {
        return resourceMapper.selectList(new LambdaQueryWrapper<Resource>()
                        .eq(Resource::getSourcePrivateResourceId, privateResourceId)
                        .orderByDesc(Resource::getCreatedAt)
                        .orderByDesc(Resource::getId))
                .stream()
                .findFirst()
                .orElse(null);
    }

    private void deleteBestEffort(Path target) {
        try {
            Files.deleteIfExists(target);
        } catch (IOException ex) {
            // Best-effort cleanup: DB state remains the source of truth.
        }
    }
}
