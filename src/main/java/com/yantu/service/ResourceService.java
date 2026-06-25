package com.yantu.service;

import com.yantu.dto.PageResult;
import com.yantu.dto.UploadedFile;
import com.yantu.entity.ResourceFile;

public interface ResourceService {
    PageResult<ResourceFile> listApprovedResources(int page, int size, String keyword, String fileType);

    PageResult<ResourceFile> listMyResources(Long userId, int page, int size, String status);

    long uploadResource(Long userId, String title, String description, UploadedFile file);

    ResourceDownload downloadResource(Long id, String loginUserRole);

    void deleteOwnResource(Long userId, Long id);
}
