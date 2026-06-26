package com.yantu.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yantu.common.api.PageResponse;
import com.yantu.common.exception.BusinessException;
import com.yantu.user.dto.AdminUserStatusRequest;
import com.yantu.user.dto.ChangePasswordRequest;
import com.yantu.user.dto.UpdateProfileRequest;
import com.yantu.user.entity.SysUser;
import com.yantu.user.mapper.SysUserMapper;
import com.yantu.user.vo.AdminUserResponse;
import com.yantu.user.vo.UserProfileResponse;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class UserService {
    private final SysUserMapper userMapper;
    private final PasswordEncoder passwordEncoder;

    public UserService(SysUserMapper userMapper, PasswordEncoder passwordEncoder) {
        this.userMapper = userMapper;
        this.passwordEncoder = passwordEncoder;
    }

    public UserProfileResponse getProfile(Long userId) {
        return toProfile(requireUser(userId));
    }

    public PageResponse<AdminUserResponse> listAdmin(int page, int size, String keyword, String status) {
        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<SysUser>()
                .eq(StringUtils.hasText(status), SysUser::getStatus, status)
                .and(StringUtils.hasText(keyword), w -> w.like(SysUser::getUsername, keyword)
                        .or().like(SysUser::getNickname, keyword)
                        .or().like(SysUser::getEmail, keyword))
                .orderByDesc(SysUser::getCreatedAt);
        Page<SysUser> result = userMapper.selectPage(Page.of(page, size), wrapper);
        return new PageResponse<>(result.getRecords().stream().map(this::toAdminResponse).toList(),
                result.getCurrent(), result.getSize(), result.getTotal());
    }

    @Transactional
    public UserProfileResponse updateProfile(Long userId, UpdateProfileRequest request) {
        SysUser user = requireUser(userId);
        if (StringUtils.hasText(request.email())) {
            boolean emailUsed = userMapper.exists(new LambdaQueryWrapper<SysUser>()
                    .eq(SysUser::getEmail, request.email())
                    .ne(SysUser::getId, userId));
            if (emailUsed) {
                throw new BusinessException(HttpStatus.CONFLICT, "邮箱已被使用");
            }
        }
        user.setNickname(request.nickname());
        user.setEmail(StringUtils.hasText(request.email()) ? request.email() : null);
        userMapper.updateById(user);
        return toProfile(user);
    }

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        SysUser user = requireUser(userId);
        if (!passwordEncoder.matches(request.oldPassword(), user.getPasswordHash())) {
            throw new BusinessException(HttpStatus.BAD_REQUEST, "原密码错误");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        userMapper.updateById(user);
    }

    @Transactional
    public void updateUserStatus(Long adminUserId, Long targetUserId, AdminUserStatusRequest request) {
        if (adminUserId.equals(targetUserId)) {
            throw new BusinessException(HttpStatus.CONFLICT, "管理员不能禁用自己的账号");
        }
        SysUser user = requireUser(targetUserId);
        user.setStatus(request.status());
        userMapper.updateById(user);
    }

    private SysUser requireUser(Long userId) {
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(HttpStatus.NOT_FOUND, "用户不存在");
        }
        return user;
    }

    private UserProfileResponse toProfile(SysUser user) {
        return new UserProfileResponse(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getEmail(),
                user.getAvatar(),
                user.getRole(),
                user.getStatus()
        );
    }

    private AdminUserResponse toAdminResponse(SysUser user) {
        return new AdminUserResponse(
                user.getId(),
                user.getUsername(),
                user.getNickname(),
                user.getEmail(),
                user.getAvatar(),
                user.getRole(),
                user.getStatus(),
                user.getLastLoginAt(),
                user.getCreatedAt()
        );
    }
}
