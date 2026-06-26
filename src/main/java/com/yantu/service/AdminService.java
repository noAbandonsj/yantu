package com.yantu.service;

import com.yantu.dto.PageResult;
import com.yantu.entity.ResourceFile;
import com.yantu.entity.User;

public interface AdminService {

    PageResult<User> listUsers(int page, int size, String keyword, String status);

    void updateUserStatus(Long adminId, Long userId, String status);

    PageResult<ResourceFile> listResources(int page, int size, String status);

    void reviewResource(Long adminId, Long resourceId, String status, String rejectReason);
}
