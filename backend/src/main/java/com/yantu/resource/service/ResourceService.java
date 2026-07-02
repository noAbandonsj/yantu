package com.yantu.resource.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yantu.common.api.PageResponse;
import com.yantu.common.exception.BusinessException;
import com.yantu.resource.dto.ResourceStatusRequest;
import com.yantu.resource.dto.ResourceUploadRequest;
import com.yantu.resource.entity.Resource;
import com.yantu.resource.mapper.ResourceMapper;
import com.yantu.resource.vo.ResourceDownload;
import com.yantu.resource.vo.ResourceResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.Set;
import java.util.UUID;

@Service
public class ResourceService {
    private static final Set<String> RESOURCE_EXTENSIONS = Set.of("pdf", "doc", "docx", "ppt", "pptx", "xls", "xlsx", "zip", "md", "txt");

    private final ResourceMapper resourceMapper;
    private final Path uploadRoot;

    public ResourceService(ResourceMapper resourceMapper, @Value("${yantu.upload.root}") String uploadRoot) {
        this.resourceMapper = resourceMapper;
        this.uploadRoot = Path.of(uploadRoot);
    }

    public PageResponse<ResourceResponse> listApproved(int page, int size, String keyword, String category) {
        LambdaQueryWrapper<Resource> wrapper = new LambdaQueryWrapper<Resource>()
                .eq(Resource::getStatus, "APPROVED")
                .eq(StringUtils.hasText(category), Resource::getCategory, category)
                .and(StringUtils.hasText(keyword), w -> w.like(Resource::getTitle, keyword)
                        .or().like(Resource::getDescription, keyword))
                .orderByDesc(Resource::getCreatedAt);
        Page<Resource> result = resourceMapper.selectPage(Page.of(page, size), wrapper);
        return new PageResponse<>(result.getRecords().stream().map(this::toResponse).toList(),
                result.getCurrent(), result.getSize(), result.getTotal());
    }

    public PageResponse<ResourceResponse> mine(Long userId, int page, int size, String status) {
        LambdaQueryWrapper<Resource> wrapper = new LambdaQueryWrapper<Resource>()
                .eq(Resource::getUploaderId, userId)
                .eq(StringUtils.hasText(status), Resource::getStatus, status)
                .orderByDesc(Resource::getCreatedAt);
        Page<Resource> result = resourceMapper.selectPage(Page.of(page, size), wrapper);
        return new PageResponse<>(result.getRecords().stream().map(this::toResponse).toList(),
                result.getCurrent(), result.getSize(), result.getTotal());
    }

    public PageResponse<ResourceResponse> listAdmin(int page, int size, String status) {
        LambdaQueryWrapper<Resource> wrapper = new LambdaQueryWrapper<Resource>()
                .eq(StringUtils.hasText(status), Resource::getStatus, status)
                .orderByDesc(Resource::getCreatedAt);
        Page<Resource> result = resourceMapper.selectPage(Page.of(page, size), wrapper);
        return new PageResponse<>(result.getRecords().stream().map(this::toResponse).toList(),
                result.getCurrent(), result.getSize(), result.getTotal());
    }

    @Transactional
    public ResourceResponse upload(Long userId, ResourceUploadRequest request, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "请选择上传文件");
        }
        String original = file.getOriginalFilename() == null ? "file" : file.getOriginalFilename();
        String ext = extension(original);
        if (!RESOURCE_EXTENSIONS.contains(ext)) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "资料类型不支持");
        }
        String month = YearMonth.now().toString().replace("-", "/");
        Path dir = uploadRoot.resolve("resources").resolve(month).normalize();
        Path target = dir.resolve(UUID.randomUUID() + "." + ext).normalize();
        if (!target.startsWith(uploadRoot.normalize())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "文件路径非法");
        }
        try {
            Files.createDirectories(dir);
            file.transferTo(target);
        } catch (IOException ex) {
            throw new BusinessException(HttpStatus.INTERNAL_SERVER_ERROR, "资料保存失败");
        }
        Resource resource = new Resource();
        resource.setTitle(request.title());
        resource.setCategory(request.category());
        resource.setDescription(request.description());
        resource.setOriginalName(original);
        resource.setStoragePath(uploadRoot.normalize().relativize(target).toString().replace('\\', '/'));
        resource.setFileSize(file.getSize());
        resource.setFileType(ext);
        resource.setUploaderId(userId);
        resource.setStatus("PENDING");
        resource.setDownloadCount(0);
        resourceMapper.insert(resource);
        return toResponse(resource);
    }

    public ResourceDownload download(Long userId, boolean admin, Long resourceId) {
        Resource resource = requireResource(resourceId);
        if (!admin && !"APPROVED".equals(resource.getStatus())) {
            throw new BusinessException(HttpStatus.FORBIDDEN, "资料不可下载");
        }
        Path target = uploadRoot.resolve(resource.getStoragePath()).normalize();
        if (!target.startsWith(uploadRoot.normalize())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "文件路径非法");
        }
        resourceMapper.incrementDownloadCount(resourceId);
        return new ResourceDownload(target, resource.getOriginalName());
    }

    @Transactional
    public void deleteMine(Long userId, Long resourceId) {
        Resource resource = requireResource(resourceId);
        if (!userId.equals(resource.getUploaderId())) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "资料不存在");
        }
        Path target = uploadRoot.resolve(resource.getStoragePath()).normalize();
        if (!target.startsWith(uploadRoot.normalize())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "文件路径非法");
        }
        resourceMapper.deleteById(resourceId);
        // Best-effort: if the disk cleanup fails (locked file, permission, etc.)
        // we still want the DB row gone. A failed delete here leaves an orphan
        // under upload.root, which is safer than rolling back a delete the user
        // already saw succeed.
        try {
            Files.deleteIfExists(target);
        } catch (IOException ex) {
            // Intentional swallow — see comment above.
        }
    }

    @Transactional
    public ResourceResponse review(Long adminUserId, Long resourceId, ResourceStatusRequest request) {
        if ("REJECTED".equals(request.status()) && !StringUtils.hasText(request.rejectReason())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "拒绝原因不能为空");
        }
        Resource resource = requireResource(resourceId);
        if ("OFFLINE".equals(request.status()) && !"APPROVED".equals(resource.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "只有已通过资料可以下架");
        }
        if (Set.of("APPROVED", "REJECTED").contains(request.status()) && !"PENDING".equals(resource.getStatus())) {
            throw new BusinessException(HttpStatus.CONFLICT, "只有待审核资料可以审核");
        }
        resource.setStatus(request.status());
        resource.setRejectReason(request.rejectReason());
        resource.setReviewerId(adminUserId);
        resource.setReviewedAt(LocalDateTime.now());
        resourceMapper.updateById(resource);
        return toResponse(resource);
    }

    private Resource requireResource(Long id) {
        Resource resource = resourceMapper.selectById(id);
        if (resource == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "资料不存在");
        }
        return resource;
    }

    private String extension(String original) {
        return original.contains(".") ? original.substring(original.lastIndexOf('.') + 1).toLowerCase() : "";
    }

    private ResourceResponse toResponse(Resource resource) {
        return new ResourceResponse(resource.getId(), resource.getTitle(), resource.getCategory(), resource.getDescription(),
                resource.getOriginalName(), resource.getFileSize(), resource.getFileType(), resource.getUploaderId(),
                resource.getStatus(), resource.getRejectReason(), resource.getDownloadCount(), resource.getCreatedAt());
    }
}
