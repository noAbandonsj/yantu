package com.yantu.resource.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.yantu.common.exception.BusinessException;
import com.yantu.resource.dto.PrivateResourcePublishRequest;
import com.yantu.resource.dto.ResourceUploadRequest;
import com.yantu.resource.entity.PrivateResource;
import com.yantu.resource.entity.Resource;
import com.yantu.resource.mapper.PrivateResourceMapper;
import com.yantu.resource.mapper.ResourceMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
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
    void uploadPrivateResourceAllowsTextExtension() {
        MockMultipartFile file = new MockMultipartFile("file", "notes.txt", "text/plain", "text".getBytes());

        service.upload(7L, new ResourceUploadRequest("资料", "数学", null), file);

        verify(privateMapper).insert(org.mockito.ArgumentMatchers.<PrivateResource>argThat(resource ->
                resource.getUserId().equals(7L)
                        && resource.getFileType().equals("txt")
                        && resource.getStoragePath().startsWith("private-resources/")));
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

    @Test
    void publishRequestCopiesPrivateFileAndCreatesPendingPublicResource() throws Exception {
        Path file = tempDir.resolve("private-resources/2026/07/a.pdf");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "content");
        PrivateResource privateResource = owned(7L, "private-resources/2026/07/a.pdf");
        when(privateMapper.selectById(1L)).thenReturn(privateResource);
        when(resourceMapper.selectList(any(Wrapper.class))).thenReturn(List.of());

        service.requestPublish(7L, 1L, new PrivateResourcePublishRequest("公开标题", "数学", "公开描述"));

        verify(resourceMapper).insert(org.mockito.ArgumentMatchers.<Resource>argThat(resource ->
                resource.getSourcePrivateResourceId().equals(1L)
                        && resource.getUploaderId().equals(7L)
                        && resource.getStatus().equals("PENDING")
                        && resource.getTitle().equals("公开标题")
                        && resource.getStoragePath().startsWith("resources/")));
    }

    @Test
    void publishRequestRejectsWhenLatestCopyIsPendingOrApproved() {
        PrivateResource privateResource = owned(7L, "private-resources/2026/07/a.pdf");
        Resource publicCopy = new Resource();
        publicCopy.setStatus("PENDING");
        when(privateMapper.selectById(1L)).thenReturn(privateResource);
        when(resourceMapper.selectList(any(Wrapper.class))).thenReturn(List.of(publicCopy));

        assertThatThrownBy(() -> service.requestPublish(7L, 1L,
                new PrivateResourcePublishRequest("公开标题", "数学", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("当前资料已有有效发布申请");

        verify(resourceMapper, never()).insert(any(Resource.class));
    }

    @Test
    void publishRequestAllowsRejectedLatestCopy() throws Exception {
        Path file = tempDir.resolve("private-resources/2026/07/a.pdf");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "content");
        PrivateResource privateResource = owned(7L, "private-resources/2026/07/a.pdf");
        Resource rejected = new Resource();
        rejected.setStatus("REJECTED");
        when(privateMapper.selectById(1L)).thenReturn(privateResource);
        when(resourceMapper.selectList(any(Wrapper.class))).thenReturn(List.of(rejected));

        service.requestPublish(7L, 1L, new PrivateResourcePublishRequest("公开标题", "数学", null));

        verify(resourceMapper).insert(any(Resource.class));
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
