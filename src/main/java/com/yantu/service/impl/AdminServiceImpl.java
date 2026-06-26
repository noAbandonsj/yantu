package com.yantu.service.impl;

import com.yantu.dao.ResourceFileDao;
import com.yantu.dao.UserDao;
import com.yantu.dao.impl.ResourceFileDaoImpl;
import com.yantu.dao.impl.UserDaoImpl;
import com.yantu.dto.PageResult;
import com.yantu.entity.ResourceFile;
import com.yantu.entity.User;
import com.yantu.exception.BusinessException;
import com.yantu.exception.ForbiddenException;
import com.yantu.exception.NotFoundException;
import com.yantu.exception.ValidationException;
import com.yantu.service.AdminService;
import com.yantu.util.DateTimeUtil;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

public class AdminServiceImpl implements AdminService {

    private static final Set<String> USER_STATUSES = Set.of("ACTIVE", "DISABLED");

    private final UserDao userDao;
    private final ResourceFileDao resourceFileDao;
    private final Supplier<LocalDateTime> nowSupplier;

    public AdminServiceImpl() {
        this(new UserDaoImpl(), new ResourceFileDaoImpl(), DateTimeUtil::now);
    }

    public AdminServiceImpl(UserDao userDao, ResourceFileDao resourceFileDao, Supplier<LocalDateTime> nowSupplier) {
        this.userDao = userDao;
        this.resourceFileDao = resourceFileDao;
        this.nowSupplier = nowSupplier;
    }

    @Override
    public PageResult<User> listUsers(int page, int size, String keyword, String status) {
        String normalizedStatus = normalizeStatus(status);
        if (normalizedStatus != null && !USER_STATUSES.contains(normalizedStatus)) {
            throw new ValidationException("用户状态不合法");
        }
        String normalizedKeyword = keyword == null ? null : keyword.trim();
        if (normalizedKeyword != null && normalizedKeyword.isEmpty()) {
            normalizedKeyword = null;
        }
        return userDao.findAdminPage(page, size, normalizedKeyword, normalizedStatus);
    }

    @Override
    public void updateUserStatus(Long adminId, Long userId, String status) {
        if (status == null || !USER_STATUSES.contains(status)) {
            throw new ValidationException("用户状态不合法");
        }
        if (adminId.equals(userId)) {
            throw new ForbiddenException("不能禁用自己的账号");
        }
        User target = userDao.findById(userId);
        if (target == null) {
            throw new NotFoundException("用户不存在");
        }
        if (!userDao.updateStatus(userId, status)) {
            throw new NotFoundException("用户不存在");
        }
    }

    private static final Set<String> RESOURCE_REVIEW_STATUSES = Set.of("APPROVED", "REJECTED", "OFFLINE");
    private static final Map<String, String> RESOURCE_TRANSITIONS = Map.of(
            "PENDING", "APPROVED|REJECTED",
            "APPROVED", "OFFLINE");

    @Override
    public PageResult<ResourceFile> listResources(int page, int size, String status) {
        String normalizedStatus = normalizeStatus(status);
        if (normalizedStatus != null && !RESOURCE_REVIEW_STATUSES.contains(normalizedStatus)
                && !"PENDING".equals(normalizedStatus)) {
            throw new ValidationException("资料状态不合法");
        }
        return resourceFileDao.findAdminPage(page, size, normalizedStatus);
    }

    @Override
    public void reviewResource(Long adminId, Long resourceId, String status, String rejectReason) {
        if (status == null || !RESOURCE_REVIEW_STATUSES.contains(status)) {
            throw new ValidationException("资料状态不合法");
        }
        ResourceFile resource = resourceFileDao.findById(resourceId);
        if (resource == null) {
            throw new NotFoundException("资料不存在");
        }
        String currentStatus = resource.getStatus();
        String allowed = RESOURCE_TRANSITIONS.get(currentStatus);
        if (allowed == null || !Arrays.asList(allowed.split("\\|")).contains(status)) {
            throw new BusinessException("INVALID_STATUS", "资料当前状态不允许该操作", 409);
        }
        String reason = null;
        if ("REJECTED".equals(status)) {
            if (rejectReason == null || rejectReason.isBlank()) {
                throw new ValidationException("拒绝原因不能为空");
            }
            reason = rejectReason.trim();
        }
        resourceFileDao.updateReviewStatus(resourceId, status, reason, adminId, nowSupplier.get());
    }

    private String normalizeStatus(String status) {
        if (status == null) {
            return null;
        }
        String trimmed = status.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
