package com.yantu.resource.service;

import com.yantu.common.exception.BusinessException;
import com.yantu.resource.dto.ResourceStatusRequest;
import com.yantu.resource.dto.ResourceUploadRequest;
import com.yantu.resource.entity.Resource;
import com.yantu.resource.mapper.ResourceMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ResourceServiceTest {
    @Mock
    private ResourceMapper resourceMapper;

    private ResourceService resourceService;

    @BeforeEach
    void setUp() {
        resourceService = new ResourceService(resourceMapper, "E:/jsp/.tmp/uploads-test");
    }

    @Test
    void rejectRequiresReason() {
        ResourceStatusRequest request = new ResourceStatusRequest("REJECTED", "");

        assertThatThrownBy(() -> resourceService.review(1L, 10L, request))
                .isInstanceOf(BusinessException.class)
                .hasMessage("拒绝原因不能为空");
    }

    @Test
    void studentCanOnlyDownloadApprovedResource() {
        Resource resource = new Resource();
        resource.setStatus("PENDING");
        when(resourceMapper.selectById(10L)).thenReturn(resource);

        assertThatThrownBy(() -> resourceService.download(2L, false, 10L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("资料不可下载");
    }

    @Test
    void uploaderCanDeleteApprovedResource() {
        Resource resource = owned("APPROVED", "resources/2026/06/abc.pdf");
        when(resourceMapper.selectById(10L)).thenReturn(resource);

        resourceService.deleteMine(1L, 10L);

        verify(resourceMapper).deleteById(10L);
    }

    @Test
    void uploaderCanDeleteOfflineResource() {
        Resource resource = owned("OFFLINE", "resources/2026/06/abc.pdf");
        when(resourceMapper.selectById(10L)).thenReturn(resource);

        resourceService.deleteMine(1L, 10L);

        verify(resourceMapper).deleteById(10L);
    }

    @Test
    void uploaderCanDeletePendingResource() {
        Resource resource = owned("PENDING", "resources/2026/06/abc.pdf");
        when(resourceMapper.selectById(10L)).thenReturn(resource);

        resourceService.deleteMine(1L, 10L);

        verify(resourceMapper).deleteById(10L);
    }

    @Test
    void cannotDeleteOtherUsersResource() {
        Resource resource = new Resource();
        resource.setUploaderId(2L);
        resource.setStatus("APPROVED");
        resource.setStoragePath("resources/2026/06/abc.pdf");
        when(resourceMapper.selectById(10L)).thenReturn(resource);

        assertThatThrownBy(() -> resourceService.deleteMine(1L, 10L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("资料不存在");

        verify(resourceMapper, never()).deleteById(anyLong());
    }

    @Test
    void storagePathTraversalRejected() {
        Resource resource = owned("APPROVED", "../../../etc/passwd");
        when(resourceMapper.selectById(10L)).thenReturn(resource);

        assertThatThrownBy(() -> resourceService.deleteMine(1L, 10L))
                .isInstanceOf(BusinessException.class)
                .hasMessage("文件路径非法");

        verify(resourceMapper, never()).deleteById(anyLong());
    }

    @Test
    void uploadAllowsTextExtension(@TempDir Path tempDir) {
        MockMultipartFile file = new MockMultipartFile("file", "notes.txt", "text/plain", "text".getBytes());
        ResourceService service = new ResourceService(resourceMapper, tempDir.toString());

        service.upload(1L, new ResourceUploadRequest("资料", "数学", null), file);

        verify(resourceMapper).insert(org.mockito.ArgumentMatchers.<Resource>argThat(resource ->
                resource.getUploaderId().equals(1L)
                        && resource.getFileType().equals("txt")
                        && resource.getStoragePath().startsWith("resources/")));
    }

    @Test
    void deleteAlsoRemovesPhysicalFile(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("resources/2026/06/abc.pdf");
        Files.createDirectories(file.getParent());
        Files.writeString(file, "test");

        ResourceService service = new ResourceService(resourceMapper, tempDir.toString());
        Resource resource = owned("APPROVED", "resources/2026/06/abc.pdf");
        when(resourceMapper.selectById(10L)).thenReturn(resource);

        service.deleteMine(1L, 10L);

        assertThat(file).doesNotExist();
        verify(resourceMapper).deleteById(10L);
    }

    private static Resource owned(String status, String storagePath) {
        Resource resource = new Resource();
        resource.setUploaderId(1L);
        resource.setStatus(status);
        resource.setStoragePath(storagePath);
        return resource;
    }
}
