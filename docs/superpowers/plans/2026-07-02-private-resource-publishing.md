# Private Resource Publishing Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Split “我的资料” into a private user library and allow users to copy selected private files into the existing public resource review flow.

**Architecture:** Add a new `private_resource` backend module/table for user-owned private files. Keep the existing `resource` table as the public resource center and add a nullable `source_private_resource_id` pointer for public copies created from private resources. The frontend uses a new `privateResources.ts` API client and rewrites `MyResourcesView.vue` as the private library, while `ResourceListView.vue` becomes read-only for public approved resources.

**Tech Stack:** Spring Boot 3.3.2, MyBatis-Plus 3.5.7, MySQL 8, Jakarta Validation, Vue 3.4, Vite 5, TypeScript 5, Element Plus 2.7.

---

## File Structure

Backend creates a focused private-resource module under `backend/src/main/java/com/yantu/resource/`:

- Create: `backend/src/main/java/com/yantu/resource/entity/PrivateResource.java` maps `private_resource`.
- Create: `backend/src/main/java/com/yantu/resource/mapper/PrivateResourceMapper.java` provides CRUD.
- Create: `backend/src/main/java/com/yantu/resource/dto/PrivateResourcePublishRequest.java` validates public copy metadata.
- Create: `backend/src/main/java/com/yantu/resource/vo/PrivateResourceResponse.java` returns private file metadata plus latest publish status.
- Create: `backend/src/main/java/com/yantu/resource/vo/PrivateResourceDownload.java` carries download file path and original name.
- Create: `backend/src/main/java/com/yantu/resource/service/PrivateResourceService.java` owns private upload/list/download/delete/publish-copy behavior.
- Create: `backend/src/main/java/com/yantu/resource/controller/PrivateResourceController.java` exposes `/api/private-resources`.
- Modify: `backend/src/main/java/com/yantu/resource/entity/Resource.java` adds `sourcePrivateResourceId`.
- Modify: `backend/src/main/resources/db/schema.sql` adds `private_resource` and the public pointer column.
- Create: `backend/src/main/resources/db/migrate-2026-07-02-private-resources.sql` upgrades existing databases.
- Test: `backend/src/test/java/com/yantu/resource/service/PrivateResourceServiceTest.java`.
- Modify: `backend/src/test/java/com/yantu/db/SchemaScriptTest.java` if schema assertions require new tables/columns.

Frontend keeps public and private APIs separate:

- Create: `frontend/src/api/privateResources.ts`.
- Modify: `frontend/src/views/resource/MyResourcesView.vue` into the private resource library.
- Modify: `frontend/src/views/resource/ResourceListView.vue` to remove direct public upload and point users to “我的资料”.
- Keep: `frontend/src/api/resources.ts` as public resource API.

Docs:

- Modify: `docs/springboot-vue3-api.md`.
- Modify: `docs/springboot-vue3-deployment.md`.
- Modify: `README.md`.
- Modify: `docs/研途助手_需求与技术设计说明书_SpringBoot_Vue3.md`.

---

### Task 1: Database Schema, Entity, Mapper, DTO, VO

**Files:**
- Modify: `backend/src/main/resources/db/schema.sql`
- Create: `backend/src/main/resources/db/migrate-2026-07-02-private-resources.sql`
- Modify: `backend/src/main/java/com/yantu/resource/entity/Resource.java`
- Create: `backend/src/main/java/com/yantu/resource/entity/PrivateResource.java`
- Create: `backend/src/main/java/com/yantu/resource/mapper/PrivateResourceMapper.java`
- Create: `backend/src/main/java/com/yantu/resource/dto/PrivateResourcePublishRequest.java`
- Create: `backend/src/main/java/com/yantu/resource/vo/PrivateResourceResponse.java`
- Create: `backend/src/main/java/com/yantu/resource/vo/PrivateResourceDownload.java`
- Test: `backend/src/test/java/com/yantu/db/SchemaScriptTest.java`

- [ ] **Step 1: Write the failing schema test**

Add assertions to `SchemaScriptTest` if it already validates required table and column names. The test should assert:

```java
assertThat(schema).contains("CREATE TABLE private_resource");
assertThat(schema).contains("source_private_resource_id BIGINT NULL");
assertThat(schema).contains("CONSTRAINT fk_private_resource_user FOREIGN KEY (user_id) REFERENCES sys_user(id)");
```

Run: `mvn -f backend/pom.xml -Dtest=SchemaScriptTest test`

Expected: FAIL because `private_resource` and `source_private_resource_id` do not exist yet.

- [ ] **Step 2: Update `schema.sql`**

Add `source_private_resource_id` to the existing `resource` table:

```sql
  source_private_resource_id BIGINT NULL,
```

Add the new table after `resource` or directly before it so the relationship is obvious:

```sql
CREATE TABLE private_resource (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  title VARCHAR(100) NOT NULL,
  category VARCHAR(50) NOT NULL,
  description VARCHAR(500) NULL,
  original_name VARCHAR(255) NOT NULL,
  storage_path VARCHAR(500) NOT NULL,
  file_size BIGINT NOT NULL,
  file_type VARCHAR(20) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_private_resource_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  KEY idx_private_resource_user_time (user_id, created_at)
) ENGINE=InnoDB;
```

If MySQL rejects a foreign key from `resource.source_private_resource_id` to `private_resource.id` because `resource` appears before `private_resource`, define `private_resource` first, then `resource`, then add:

```sql
  CONSTRAINT fk_resource_source_private FOREIGN KEY (source_private_resource_id) REFERENCES private_resource(id) ON DELETE SET NULL,
```

- [ ] **Step 3: Add migration script**

Create `backend/src/main/resources/db/migrate-2026-07-02-private-resources.sql`:

```sql
USE yantu_assistant_v2;

CREATE TABLE IF NOT EXISTS private_resource (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  title VARCHAR(100) NOT NULL,
  category VARCHAR(50) NOT NULL,
  description VARCHAR(500) NULL,
  original_name VARCHAR(255) NOT NULL,
  storage_path VARCHAR(500) NOT NULL,
  file_size BIGINT NOT NULL,
  file_type VARCHAR(20) NOT NULL,
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  CONSTRAINT fk_private_resource_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  KEY idx_private_resource_user_time (user_id, created_at)
) ENGINE=InnoDB;

ALTER TABLE resource
  ADD COLUMN source_private_resource_id BIGINT NULL AFTER reviewed_at,
  ADD CONSTRAINT fk_resource_source_private
    FOREIGN KEY (source_private_resource_id) REFERENCES private_resource(id) ON DELETE SET NULL;
```

- [ ] **Step 4: Add backend model classes**

Create `PrivateResource.java`:

```java
package com.yantu.resource.entity;

import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@TableName("private_resource")
public class PrivateResource {
    private Long id;
    private Long userId;
    private String title;
    private String category;
    private String description;
    private String originalName;
    private String storagePath;
    private Long fileSize;
    private String fileType;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}
```

Create `PrivateResourceMapper.java`:

```java
package com.yantu.resource.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yantu.resource.entity.PrivateResource;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface PrivateResourceMapper extends BaseMapper<PrivateResource> {
}
```

Modify `Resource.java`:

```java
private Long sourcePrivateResourceId;
```

Create `PrivateResourcePublishRequest.java`:

```java
package com.yantu.resource.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record PrivateResourcePublishRequest(@NotBlank String title,
                                            @NotBlank String category,
                                            @Size(max = 500) String description) {
}
```

Create `PrivateResourceResponse.java`:

```java
package com.yantu.resource.vo;

import java.time.LocalDateTime;

public record PrivateResourceResponse(Long id, String title, String category, String description,
                                      String originalName, Long fileSize, String fileType,
                                      String publishStatus, String rejectReason,
                                      LocalDateTime createdAt) {
}
```

Create `PrivateResourceDownload.java`:

```java
package com.yantu.resource.vo;

import java.nio.file.Path;

public record PrivateResourceDownload(Path path, String originalName) {
}
```

- [ ] **Step 5: Run schema tests**

Run: `mvn -f backend/pom.xml -Dtest=SchemaScriptTest test`

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add backend/src/main/resources/db/schema.sql backend/src/main/resources/db/migrate-2026-07-02-private-resources.sql backend/src/main/java/com/yantu/resource/entity/Resource.java backend/src/main/java/com/yantu/resource/entity/PrivateResource.java backend/src/main/java/com/yantu/resource/mapper/PrivateResourceMapper.java backend/src/main/java/com/yantu/resource/dto/PrivateResourcePublishRequest.java backend/src/main/java/com/yantu/resource/vo/PrivateResourceResponse.java backend/src/main/java/com/yantu/resource/vo/PrivateResourceDownload.java backend/src/test/java/com/yantu/db/SchemaScriptTest.java
git commit -m "feat(resource): add private resource schema"
```

---

### Task 2: Private Resource Upload, List, Download, Delete Service

**Files:**
- Create: `backend/src/main/java/com/yantu/resource/service/PrivateResourceService.java`
- Test: `backend/src/test/java/com/yantu/resource/service/PrivateResourceServiceTest.java`

- [ ] **Step 1: Write failing service tests**

Create `PrivateResourceServiceTest.java` with these tests:

```java
package com.yantu.resource.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.yantu.common.exception.BusinessException;
import com.yantu.resource.entity.PrivateResource;
import com.yantu.resource.mapper.PrivateResourceMapper;
import com.yantu.resource.mapper.ResourceMapper;
import com.yantu.resource.dto.ResourceUploadRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({"rawtypes", "unchecked"})
class PrivateResourceServiceTest {
    @Mock
    private PrivateResourceMapper privateMapper;
    @Mock
    private ResourceMapper resourceMapper;

    @TempDir
    Path tempDir;

    private PrivateResourceService service;

    @BeforeEach
    void setUp() {
        service = new PrivateResourceService(privateMapper, resourceMapper, tempDir.toString());
    }

    @Test
    void uploadPrivateResourceWritesCurrentUserAndPrivatePath() {
        MockMultipartFile file = new MockMultipartFile("file", "notes.pdf", "application/pdf", "pdf".getBytes());

        service.upload(7L, new ResourceUploadRequest("数学资料", "数学", "复盘"), file);

        verify(privateMapper).insert(org.mockito.ArgumentMatchers.<PrivateResource>argThat(resource ->
                resource.getUserId().equals(7L)
                        && resource.getTitle().equals("数学资料")
                        && resource.getStoragePath().startsWith("private-resources/")));
    }

    @Test
    void uploadPrivateResourceRejectsUnsupportedExtension() {
        MockMultipartFile file = new MockMultipartFile("file", "notes.exe", "application/octet-stream", "x".getBytes());

        assertThatThrownBy(() -> service.upload(7L, new ResourceUploadRequest("资料", "数学", null), file))
                .isInstanceOf(BusinessException.class)
                .hasMessage("资料类型不支持");

        verify(privateMapper, never()).insert(any(PrivateResource.class));
    }

    @Test
    void downloadRequiresOwner() {
        PrivateResource resource = owned(8L, "private-resources/2026/07/a.pdf");
        when(privateMapper.selectById(1L)).thenReturn(resource);

        assertThatThrownBy(() -> service.download(7L, 1L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("资料不存在");
    }

    @Test
    void deletePrivateResourceRemovesDatabaseRowAndPhysicalFile() throws Exception {
        Path file = tempDir.resolve("private-resources/2026/07/a.pdf");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "content");
        PrivateResource resource = owned(7L, "private-resources/2026/07/a.pdf");
        when(privateMapper.selectById(1L)).thenReturn(resource);

        service.delete(7L, 1L);

        verify(privateMapper).deleteById(1L);
        assertThat(file).doesNotExist();
    }

    private static PrivateResource owned(Long userId, String storagePath) {
        PrivateResource resource = new PrivateResource();
        resource.setId(1L);
        resource.setUserId(userId);
        resource.setTitle("资料");
        resource.setCategory("数学");
        resource.setOriginalName("a.pdf");
        resource.setStoragePath(storagePath);
        resource.setFileType("pdf");
        resource.setFileSize(10L);
        return resource;
    }
}
```

Run: `mvn -f backend/pom.xml -Dtest=PrivateResourceServiceTest test`

Expected: FAIL because `PrivateResourceService` does not exist.

- [ ] **Step 2: Implement `PrivateResourceService` core methods**

Create `PrivateResourceService.java`:

```java
package com.yantu.resource.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yantu.common.api.PageResponse;
import com.yantu.common.exception.BusinessException;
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
import java.util.Comparator;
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
        privateMapper.insert(resource);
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
        try {
            Files.deleteIfExists(target);
        } catch (IOException ex) {
            // Best-effort cleanup: DB delete should not roll back because the file is locked.
        }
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
}
```

- [ ] **Step 3: Run service tests**

Run: `mvn -f backend/pom.xml -Dtest=PrivateResourceServiceTest test`

Expected: PASS.

- [ ] **Step 4: Commit**

```bash
git add backend/src/main/java/com/yantu/resource/service/PrivateResourceService.java backend/src/test/java/com/yantu/resource/service/PrivateResourceServiceTest.java
git commit -m "feat(resource): add private resource service"
```

---

### Task 3: Publish Request Copy Flow

**Files:**
- Modify: `backend/src/main/java/com/yantu/resource/service/PrivateResourceService.java`
- Modify: `backend/src/test/java/com/yantu/resource/service/PrivateResourceServiceTest.java`

- [ ] **Step 1: Add failing publish tests**

Append these tests to `PrivateResourceServiceTest`:

```java
@Test
void publishRequestCopiesPrivateFileAndCreatesPendingPublicResource() throws Exception {
    Path file = tempDir.resolve("private-resources/2026/07/a.pdf");
    Files.createDirectories(file.getParent());
    Files.writeString(file, "content");
    PrivateResource privateResource = owned(7L, "private-resources/2026/07/a.pdf");
    when(privateMapper.selectById(1L)).thenReturn(privateResource);
    when(resourceMapper.selectList(any(Wrapper.class))).thenReturn(java.util.List.of());

    service.requestPublish(7L, 1L, new com.yantu.resource.dto.PrivateResourcePublishRequest("公开标题", "数学", "公开描述"));

    verify(resourceMapper).insert(org.mockito.ArgumentMatchers.<com.yantu.resource.entity.Resource>argThat(resource ->
            resource.getSourcePrivateResourceId().equals(1L)
                    && resource.getUploaderId().equals(7L)
                    && resource.getStatus().equals("PENDING")
                    && resource.getTitle().equals("公开标题")
                    && resource.getStoragePath().startsWith("resources/")));
}

@Test
void publishRequestRejectsWhenLatestCopyIsPendingOrApproved() {
    PrivateResource privateResource = owned(7L, "private-resources/2026/07/a.pdf");
    com.yantu.resource.entity.Resource publicCopy = new com.yantu.resource.entity.Resource();
    publicCopy.setStatus("PENDING");
    when(privateMapper.selectById(1L)).thenReturn(privateResource);
    when(resourceMapper.selectList(any(Wrapper.class))).thenReturn(java.util.List.of(publicCopy));

    assertThatThrownBy(() -> service.requestPublish(7L, 1L,
            new com.yantu.resource.dto.PrivateResourcePublishRequest("公开标题", "数学", null)))
            .isInstanceOf(BusinessException.class)
            .hasMessage("当前资料已有有效发布申请");

    verify(resourceMapper, never()).insert(any(com.yantu.resource.entity.Resource.class));
}

@Test
void publishRequestAllowsRejectedLatestCopy() throws Exception {
    Path file = tempDir.resolve("private-resources/2026/07/a.pdf");
    Files.createDirectories(file.getParent());
    Files.writeString(file, "content");
    PrivateResource privateResource = owned(7L, "private-resources/2026/07/a.pdf");
    com.yantu.resource.entity.Resource rejected = new com.yantu.resource.entity.Resource();
    rejected.setStatus("REJECTED");
    when(privateMapper.selectById(1L)).thenReturn(privateResource);
    when(resourceMapper.selectList(any(Wrapper.class))).thenReturn(java.util.List.of(rejected));

    service.requestPublish(7L, 1L, new com.yantu.resource.dto.PrivateResourcePublishRequest("公开标题", "数学", null));

    verify(resourceMapper).insert(any(com.yantu.resource.entity.Resource.class));
}
```

Run: `mvn -f backend/pom.xml -Dtest=PrivateResourceServiceTest test`

Expected: FAIL because `requestPublish` is not implemented.

- [ ] **Step 2: Implement publish copying**

Add this method to `PrivateResourceService`:

```java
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
        try {
            Files.deleteIfExists(target);
        } catch (IOException ignored) {
            // Best-effort cleanup of the copied public file.
        }
        throw ex;
    }
    return toResponse(privateResource);
}

private Path publicTarget(String ext) {
    String month = YearMonth.now().toString().replace("-", "/");
    Path target = uploadRoot.resolve("resources").resolve(month).resolve(UUID.randomUUID() + "." + ext).normalize();
    if (!target.startsWith(uploadRoot.normalize())) {
        throw new BusinessException(HttpStatus.BAD_REQUEST, "文件路径非法");
    }
    return target;
}
```

Add import:

```java
import com.yantu.resource.dto.PrivateResourcePublishRequest;
```

- [ ] **Step 3: Run publish tests**

Run: `mvn -f backend/pom.xml -Dtest=PrivateResourceServiceTest test`

Expected: PASS.

- [ ] **Step 4: Commit**

```bash
git add backend/src/main/java/com/yantu/resource/service/PrivateResourceService.java backend/src/test/java/com/yantu/resource/service/PrivateResourceServiceTest.java
git commit -m "feat(resource): add private publish request flow"
```

---

### Task 4: Private Resource Controller and API Contract

**Files:**
- Create: `backend/src/main/java/com/yantu/resource/controller/PrivateResourceController.java`
- Modify: `docs/springboot-vue3-api.md`
- Test: `backend/src/test/java/com/yantu/web/ControllerContractTest.java`

- [ ] **Step 1: Add failing controller contract assertions**

If `ControllerContractTest` checks mappings, add assertions for:

```java
assertThat(paths).contains("/api/private-resources");
assertThat(paths).contains("/api/private-resources/{id}/download");
assertThat(paths).contains("/api/private-resources/{id}/publish-requests");
```

Run: `mvn -f backend/pom.xml -Dtest=ControllerContractTest test`

Expected: FAIL because the controller does not exist.

- [ ] **Step 2: Implement controller**

Create `PrivateResourceController.java`:

```java
package com.yantu.resource.controller;

import com.yantu.common.api.ApiResponse;
import com.yantu.common.api.PageResponse;
import com.yantu.resource.dto.PrivateResourcePublishRequest;
import com.yantu.resource.dto.ResourceUploadRequest;
import com.yantu.resource.service.PrivateResourceService;
import com.yantu.resource.vo.PrivateResourceDownload;
import com.yantu.resource.vo.PrivateResourceResponse;
import com.yantu.security.LoginUser;
import jakarta.validation.Valid;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@RestController
@RequestMapping("/api/private-resources")
public class PrivateResourceController {
    private final PrivateResourceService privateResourceService;

    public PrivateResourceController(PrivateResourceService privateResourceService) {
        this.privateResourceService = privateResourceService;
    }

    @GetMapping
    public ApiResponse<PageResponse<PrivateResourceResponse>> list(@AuthenticationPrincipal LoginUser user,
                                                                   @RequestParam(defaultValue = "1") int page,
                                                                   @RequestParam(defaultValue = "10") int size,
                                                                   @RequestParam(required = false) String keyword,
                                                                   @RequestParam(required = false) String category,
                                                                   @RequestParam(required = false) String publishStatus) {
        return ApiResponse.success(privateResourceService.list(user.id(), page, size, keyword, category, publishStatus));
    }

    @PostMapping
    public ApiResponse<PrivateResourceResponse> upload(@AuthenticationPrincipal LoginUser user,
                                                       @Valid @ModelAttribute ResourceUploadRequest request,
                                                       @RequestPart("file") MultipartFile file) {
        return ApiResponse.success(privateResourceService.upload(user.id(), request, file));
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<Resource> download(@AuthenticationPrincipal LoginUser user, @PathVariable Long id) {
        PrivateResourceDownload download = privateResourceService.download(user.id(), id);
        String encodedName = URLEncoder.encode(download.originalName(), StandardCharsets.UTF_8)
                .replace("+", "%20");
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_OCTET_STREAM)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + encodedName + "\"; filename*=UTF-8''" + encodedName)
                .body(new FileSystemResource(download.path()));
    }

    @DeleteMapping("/{id}")
    public ApiResponse<Void> delete(@AuthenticationPrincipal LoginUser user, @PathVariable Long id) {
        privateResourceService.delete(user.id(), id);
        return ApiResponse.success(null);
    }

    @PostMapping("/{id}/publish-requests")
    public ApiResponse<PrivateResourceResponse> requestPublish(@AuthenticationPrincipal LoginUser user,
                                                               @PathVariable Long id,
                                                               @Valid @RequestBody PrivateResourcePublishRequest request) {
        return ApiResponse.success(privateResourceService.requestPublish(user.id(), id, request));
    }
}
```

- [ ] **Step 3: Document API contract**

Add these entries to `docs/springboot-vue3-api.md`:

```markdown
- `GET /api/private-resources`
- `POST /api/private-resources`
- `GET /api/private-resources/{id}/download`
- `DELETE /api/private-resources/{id}`
- `POST /api/private-resources/{id}/publish-requests`
```

Add a “我的私有资料” section describing request/response fields, publish status values, and 409 on duplicate effective publish request.

- [ ] **Step 4: Run controller and full backend tests**

Run: `mvn -f backend/pom.xml -Dtest=ControllerContractTest test`

Expected: PASS.

Run: `mvn -f backend/pom.xml test`

Expected: PASS.

- [ ] **Step 5: Commit**

```bash
git add backend/src/main/java/com/yantu/resource/controller/PrivateResourceController.java backend/src/test/java/com/yantu/web/ControllerContractTest.java docs/springboot-vue3-api.md
git commit -m "feat(resource): expose private resource api"
```

---

### Task 5: Frontend API Client

**Files:**
- Create: `frontend/src/api/privateResources.ts`

- [ ] **Step 1: Create private API client**

Create `frontend/src/api/privateResources.ts`:

```ts
import { http, unwrap, type ApiResponse, type PageResponse } from './http'

export type PrivatePublishStatus = 'UNPUBLISHED' | 'PENDING' | 'APPROVED' | 'REJECTED' | 'OFFLINE'

export interface PrivateResourceItem {
  id: number
  title: string
  category: string
  description?: string
  originalName: string
  fileType: string
  fileSize: number
  publishStatus: PrivatePublishStatus
  rejectReason?: string
  createdAt: string
}

export interface PrivateResourceQuery {
  page?: number
  size?: number
  keyword?: string
  category?: string
  publishStatus?: PrivatePublishStatus | ''
}

export interface PrivateResourceUploadRequest {
  title: string
  category: string
  description?: string
}

export interface PrivateResourcePublishRequest {
  title: string
  category: string
  description?: string
}

export function listPrivateResources(params: PrivateResourceQuery) {
  return unwrap<PageResponse<PrivateResourceItem>>(http.get<unknown, ApiResponse<PageResponse<PrivateResourceItem>>>('/private-resources', { params }))
}

export function uploadPrivateResource(data: PrivateResourceUploadRequest, file: File) {
  const form = new FormData()
  form.append('title', data.title)
  form.append('category', data.category)
  if (data.description) form.append('description', data.description)
  form.append('file', file)
  return unwrap<PrivateResourceItem>(http.post<unknown, ApiResponse<PrivateResourceItem>>('/private-resources', form))
}

export async function downloadPrivateResource(id: number) {
  const res = await fetch(`/api/private-resources/${id}/download`, {
    headers: { Authorization: `Bearer ${localStorage.getItem('accessToken') || ''}` }
  })
  if (!res.ok) throw new Error('下载失败')
  const blob = await res.blob()
  const disposition = res.headers.get('content-disposition') || ''
  const match = /filename\*?=(?:UTF-8'')?([^;]+)/i.exec(disposition)
  const filename = match ? decodeURIComponent(match[1].replace(/["']/g, '')) : `private-resource-${id}`
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.click()
  URL.revokeObjectURL(url)
}

export function deletePrivateResource(id: number) {
  return unwrap<void>(http.delete<unknown, ApiResponse<void>>(`/private-resources/${id}`))
}

export function requestPrivateResourcePublish(id: number, data: PrivateResourcePublishRequest) {
  return unwrap<PrivateResourceItem>(http.post<unknown, ApiResponse<PrivateResourceItem>>(`/private-resources/${id}/publish-requests`, data))
}
```

- [ ] **Step 2: Run TypeScript check**

Run: `npm run build`

Expected: PASS. The new file may be unused until Task 6, but TypeScript must compile.

- [ ] **Step 3: Commit**

```bash
git add frontend/src/api/privateResources.ts
git commit -m "feat(resource): add private resource frontend api"
```

---

### Task 6: Rewrite “我的资料” as Private Library

**Files:**
- Modify: `frontend/src/views/resource/MyResourcesView.vue`

- [ ] **Step 1: Replace public-resource imports**

Use these imports:

```ts
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules, type UploadFile } from 'element-plus'
import { Search, Upload, Download, Delete, Paperclip, Promotion } from '@element-plus/icons-vue'
import {
  listPrivateResources,
  uploadPrivateResource,
  downloadPrivateResource,
  deletePrivateResource,
  requestPrivateResourcePublish,
  type PrivateResourceItem,
  type PrivateResourceQuery,
  type PrivatePublishStatus
} from '../../api/privateResources'
import PageHeader from '../../components/PageHeader.vue'
```

- [ ] **Step 2: Add state and helpers**

Use this state in `<script setup>`:

```ts
const list = ref<PrivateResourceItem[]>([])
const loading = ref(false)
const total = ref(0)
const query = reactive<PrivateResourceQuery>({ page: 1, size: 10 })

const uploadVisible = ref(false)
const uploading = ref(false)
const uploadFormRef = ref<FormInstance>()
const file = ref<File | null>(null)
const fileList = ref<UploadFile[]>([])
const uploadForm = reactive({ title: '', category: '', description: '' })

const publishVisible = ref(false)
const publishing = ref(false)
const publishingRow = ref<PrivateResourceItem | null>(null)
const publishFormRef = ref<FormInstance>()
const publishForm = reactive({ title: '', category: '', description: '' })

const rules: FormRules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  category: [{ required: true, message: '请输入分类', trigger: 'blur' }]
}

function formatSize(bytes: number) {
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / 1024 / 1024).toFixed(1) + ' MB'
}

function statusType(s: PrivatePublishStatus) {
  return s === 'APPROVED' ? 'success' : s === 'PENDING' ? 'warning' : s === 'REJECTED' ? 'danger' : s === 'OFFLINE' ? 'info' : ''
}

function statusText(s: PrivatePublishStatus) {
  if (s === 'APPROVED') return '已发布'
  if (s === 'PENDING') return '待审核'
  if (s === 'REJECTED') return '已拒绝'
  if (s === 'OFFLINE') return '已下架'
  return '未发布'
}

function canPublish(row: PrivateResourceItem) {
  return row.publishStatus === 'UNPUBLISHED' || row.publishStatus === 'REJECTED' || row.publishStatus === 'OFFLINE'
}
```

- [ ] **Step 3: Add actions**

Use these functions:

```ts
async function load() {
  loading.value = true
  try {
    const page = await listPrivateResources(query)
    list.value = page.records
    total.value = page.total
  } catch {
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

function onFile(f: UploadFile) {
  file.value = f.raw ?? null
}

function onRemove() {
  file.value = null
}

async function upload() {
  if (!uploadFormRef.value) return
  const valid = await uploadFormRef.value.validate().catch(() => false)
  if (!valid) return
  if (!file.value) {
    ElMessage.error('请选择文件')
    return
  }
  uploading.value = true
  try {
    await uploadPrivateResource({ title: uploadForm.title, category: uploadForm.category, description: uploadForm.description || undefined }, file.value)
    ElMessage.success('已保存到我的资料')
    uploadVisible.value = false
    Object.assign(uploadForm, { title: '', category: '', description: '' })
    file.value = null
    fileList.value = []
    await load()
  } catch (err: unknown) {
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || '上传失败'
    ElMessage.error(message)
  } finally {
    uploading.value = false
  }
}

async function download(row: PrivateResourceItem) {
  try {
    await downloadPrivateResource(row.id)
  } catch {
    ElMessage.error('下载失败')
  }
}

async function remove(row: PrivateResourceItem) {
  const confirmed = await ElMessageBox.confirm(`确定删除「${row.title}」吗？已发布到资料中心的公共副本不会被删除。`, '删除资料', { type: 'warning' })
    .then(() => true)
    .catch(() => false)
  if (!confirmed) return
  try {
    await deletePrivateResource(row.id)
    ElMessage.success('删除成功')
    await load()
  } catch {
    ElMessage.error('删除失败')
  }
}

function openPublish(row: PrivateResourceItem) {
  publishingRow.value = row
  Object.assign(publishForm, {
    title: row.title,
    category: row.category,
    description: row.description || ''
  })
  publishVisible.value = true
}

async function submitPublish() {
  if (!publishFormRef.value || !publishingRow.value) return
  const valid = await publishFormRef.value.validate().catch(() => false)
  if (!valid) return
  publishing.value = true
  try {
    await requestPrivateResourcePublish(publishingRow.value.id, {
      title: publishForm.title,
      category: publishForm.category,
      description: publishForm.description || undefined
    })
    ElMessage.success('已提交发布申请，等待管理员审核')
    publishVisible.value = false
    publishingRow.value = null
    await load()
  } catch (err: unknown) {
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || '申请发布失败'
    ElMessage.error(message)
  } finally {
    publishing.value = false
  }
}

onMounted(load)
```

- [ ] **Step 4: Replace template**

Template must include:

```vue
<PageHeader title="我的资料" subtitle="个人私有资料库，可申请发布到资料中心">
  <template #actions>
    <el-button type="primary" @click="uploadVisible = true">
      <el-icon><Upload /></el-icon>
      <span>上传到我的资料</span>
    </el-button>
  </template>
</PageHeader>
```

Filters:

```vue
<el-form inline>
  <el-form-item label="关键词">
    <el-input v-model="query.keyword" clearable style="width: 180px" @change="load" />
  </el-form-item>
  <el-form-item label="发布状态">
    <el-select v-model="query.publishStatus" clearable style="width: 140px" @change="load">
      <el-option label="未发布" value="UNPUBLISHED" />
      <el-option label="待审核" value="PENDING" />
      <el-option label="已发布" value="APPROVED" />
      <el-option label="已拒绝" value="REJECTED" />
      <el-option label="已下架" value="OFFLINE" />
    </el-select>
  </el-form-item>
  <el-form-item>
    <el-button @click="load">
      <el-icon><Search /></el-icon>
      <span>查询</span>
    </el-button>
  </el-form-item>
</el-form>
```

Actions:

```vue
<el-button size="small" @click="download(row)">
  <el-icon><Download /></el-icon>
  <span>下载</span>
</el-button>
<el-button size="small" type="primary" :disabled="!canPublish(row)" @click="openPublish(row)">
  <el-icon><Promotion /></el-icon>
  <span>{{ row.publishStatus === 'UNPUBLISHED' ? '申请发布' : '重新申请' }}</span>
</el-button>
<el-button size="small" type="danger" @click="remove(row)">
  <el-icon><Delete /></el-icon>
  <span>删除</span>
</el-button>
```

Add upload and publish dialogs using Element Plus forms, reusing the same accept list:

```vue
accept=".pdf,.doc,.docx,.ppt,.pptx,.xls,.xlsx,.zip,.md,.txt"
```

- [ ] **Step 5: Build frontend**

Run: `npm run build`

Expected: PASS.

- [ ] **Step 6: Commit**

```bash
git add frontend/src/views/resource/MyResourcesView.vue
git commit -m "feat(resource): make my resources private library"
```

---

### Task 7: Make Public Resource Center Read-Only for Uploads

**Files:**
- Modify: `frontend/src/views/resource/ResourceListView.vue`
- Modify: `frontend/src/api/resources.ts` only if `uploadResource` becomes unused and local lint requires removal

- [ ] **Step 1: Remove public upload dialog from `ResourceListView.vue`**

Replace the header action with navigation to private resources:

```vue
<template #actions>
  <el-button type="primary" @click="$router.push('/resources/mine')">
    <el-icon><Upload /></el-icon>
    <span>去我的资料上传</span>
  </el-button>
</template>
```

Remove from the template:

```vue
<el-dialog v-model="uploadVisible" title="上传资料" width="500px">
```

Remove upload state and functions from `<script setup>`:

```ts
const uploadVisible = ref(false)
const uploading = ref(false)
const formRef = ref<FormInstance>()
const file = ref<File | null>(null)
const fileList = ref<UploadFile[]>([])
const form = reactive({ title: '', category: '', description: '' })
const rules: FormRules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  category: [{ required: true, message: '请输入分类', trigger: 'blur' }]
}
function onFile(f: UploadFile) {
  file.value = f.raw ?? null
}
function onRemove() {
  file.value = null
}
async function upload() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  if (!file.value) {
    ElMessage.error('请选择文件')
    return
  }
  uploading.value = true
  try {
    await uploadResource({ title: form.title, category: form.category, description: form.description || undefined }, file.value)
    ElMessage.success('上传成功，等待管理员审核')
    uploadVisible.value = false
    Object.assign(form, { title: '', category: '', description: '' })
    file.value = null
    fileList.value = []
  } catch (err: unknown) {
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || '上传失败'
    ElMessage.error(message)
  } finally {
    uploading.value = false
  }
}
```

Remove unused imports:

```ts
type FormInstance, type FormRules, type UploadFile, Paperclip, uploadResource
```

- [ ] **Step 2: Build frontend**

Run: `npm run build`

Expected: PASS.

- [ ] **Step 3: Commit**

```bash
git add frontend/src/views/resource/ResourceListView.vue frontend/src/api/resources.ts
git commit -m "feat(resource): route uploads through private resources"
```

---

### Task 8: Documentation and Deployment Updates

**Files:**
- Modify: `README.md`
- Modify: `docs/springboot-vue3-deployment.md`
- Modify: `docs/springboot-vue3-api.md`
- Modify: `docs/研途助手_需求与技术设计说明书_SpringBoot_Vue3.md`

- [ ] **Step 1: Update migration instructions**

Add after existing migration scripts:

```powershell
mysql -u root -p < backend/src/main/resources/db/migrate-2026-07-02-private-resources.sql
```

Explain:

```markdown
`migrate-2026-07-02-private-resources.sql` 会新增 `private_resource` 私有资料表，并为公共 `resource` 表增加 `source_private_resource_id`，用于从私有资料复制生成公共发布申请。
```

- [ ] **Step 2: Update API docs**

Add a new section:

```markdown
## 我的私有资料

`/api/private-resources` 是个人私有资料库接口；它不进入公共资料中心审核流。公共发布通过 `POST /api/private-resources/{id}/publish-requests` 复制文件并创建公共 `resource(PENDING)`。
```

Document publish statuses:

```markdown
`publishStatus` 取值：`UNPUBLISHED` / `PENDING` / `APPROVED` / `REJECTED` / `OFFLINE`。
```

- [ ] **Step 3: Update design document**

In `3.7 资料中心`, distinguish:

```markdown
我的资料：个人私有资料库，新上传默认私有，可下载、删除，也可申请发布。
资料中心：公共资料库，只展示审核通过的公共资料。
```

Add `private_resource` to the database table list.

- [ ] **Step 4: Commit**

```bash
git add README.md docs/springboot-vue3-deployment.md docs/springboot-vue3-api.md docs/研途助手_需求与技术设计说明书_SpringBoot_Vue3.md
git commit -m "docs(resource): document private resources"
```

---

### Task 9: Final Verification

**Files:**
- All files touched by Tasks 1-8

- [ ] **Step 1: Run backend tests**

Run:

```powershell
$env:JAVA_HOME='D:\Java\jdk17'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn -f backend\pom.xml test
```

Expected: `BUILD SUCCESS` and zero test failures.

- [ ] **Step 2: Run frontend build**

Run:

```powershell
cd frontend
npm run build
```

Expected: `✓ built` and exit code 0. Existing chunk-size warnings are acceptable.

- [ ] **Step 3: Run diff whitespace check**

Run:

```powershell
git diff --check
```

Expected: exit code 0.

- [ ] **Step 4: Manual smoke check**

Start backend and frontend:

```powershell
$env:JAVA_HOME='D:\Java\jdk17'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn -f backend\pom.xml spring-boot:run
```

```powershell
cd frontend
npm run dev
```

Smoke path:

1. Login as `student`.
2. Open `/resources/mine`.
3. Upload a private PDF.
4. Confirm it appears with `未发布`.
5. Download it.
6. Apply to publish with edited title/description.
7. Confirm status becomes `待审核`.
8. Open admin resources and confirm a pending public record exists.
9. Approve it.
10. Open `/resources` and confirm the public copy appears.
11. Delete the private resource and confirm the public copy remains downloadable.

- [ ] **Step 5: Commit final fixes if needed**

If verification forces follow-up fixes, commit them:

```bash
git add backend/src/main/java/com/yantu/resource backend/src/test/java/com/yantu/resource frontend/src/api/privateResources.ts frontend/src/views/resource docs README.md
git commit -m "fix(resource): stabilize private resource publishing"
```
