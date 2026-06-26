package com.yantu.dao;

import com.yantu.dto.PageResult;
import com.yantu.entity.ResourceFile;
import java.sql.Connection;
import java.time.LocalDateTime;

public interface ResourceFileDao {
    PageResult<ResourceFile> findApprovedPage(int page, int size, String keyword, String fileType);

    PageResult<ResourceFile> findByUploader(Long uploadUserId, int page, int size, String status);

    ResourceFile findById(Long id);

    ResourceFile findByIdAndUploader(Long id, Long uploadUserId);

    long insert(Connection conn, ResourceFile resourceFile);

    boolean deletePendingOrRejectedByIdAndUploader(Long id, Long uploadUserId);

    boolean incrementDownloadCount(Long id);

    PageResult<ResourceFile> findAdminPage(int page, int size, String status);

    boolean updateReviewStatus(Long id, String status, String rejectReason, Long reviewUserId,
                               LocalDateTime reviewTime);
}
