package com.yantu.dao;

import com.yantu.dto.PageResult;
import com.yantu.entity.ResourceFile;
import java.sql.Connection;

public interface ResourceFileDao {
    PageResult<ResourceFile> findApprovedPage(int page, int size, String keyword, String fileType);

    PageResult<ResourceFile> findByUploader(Long uploadUserId, int page, int size, String status);

    ResourceFile findById(Long id);

    ResourceFile findByIdAndUploader(Long id, Long uploadUserId);

    long insert(Connection conn, ResourceFile resourceFile);

    boolean deletePendingOrRejectedByIdAndUploader(Long id, Long uploadUserId);

    boolean incrementDownloadCount(Long id);
}
