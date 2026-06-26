package com.yantu.resource.service;

import com.yantu.common.exception.BusinessException;
import com.yantu.resource.dto.ResourceStatusRequest;
import com.yantu.resource.entity.Resource;
import com.yantu.resource.mapper.ResourceMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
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
}
