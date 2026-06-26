package com.yantu.user.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.yantu.common.exception.BusinessException;
import com.yantu.user.dto.AdminUserStatusRequest;
import com.yantu.user.dto.ChangePasswordRequest;
import com.yantu.user.entity.SysUser;
import com.yantu.user.mapper.SysUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({"rawtypes", "unchecked"})
class UserServiceTest {
    @Mock
    private SysUserMapper userMapper;

    private UserService userService;
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        userService = new UserService(userMapper, passwordEncoder);
    }

    @Test
    void adminCannotDisableSelf() {
        assertThatThrownBy(() -> userService.updateUserStatus(1L, 1L, new AdminUserStatusRequest("DISABLED")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("管理员不能禁用自己的账号");
    }

    @Test
    void changePasswordRejectsWrongOldPassword() {
        SysUser user = new SysUser();
        user.setId(1L);
        user.setPasswordHash(passwordEncoder.encode("Oldpass123"));
        when(userMapper.selectById(1L)).thenReturn(user);

        assertThatThrownBy(() -> userService.changePassword(1L, new ChangePasswordRequest("bad", "Newpass123")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("原密码错误");
    }

    @Test
    void updateProfileRejectsUsedEmail() {
        SysUser user = new SysUser();
        user.setId(1L);
        when(userMapper.selectById(1L)).thenReturn(user);
        when(userMapper.exists(any(Wrapper.class))).thenReturn(true);

        assertThatThrownBy(() -> userService.updateProfile(1L, new com.yantu.user.dto.UpdateProfileRequest("学生", "used@example.com")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("邮箱已被使用");
    }
}
