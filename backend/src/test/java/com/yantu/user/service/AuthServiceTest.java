package com.yantu.user.service;

import com.baomidou.mybatisplus.core.conditions.Wrapper;
import com.yantu.common.exception.BusinessException;
import com.yantu.security.JwtProperties;
import com.yantu.security.JwtService;
import com.yantu.user.dto.LoginRequest;
import com.yantu.user.dto.RegisterRequest;
import com.yantu.user.entity.SysUser;
import com.yantu.user.mapper.SysUserMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({"rawtypes", "unchecked"})
class AuthServiceTest {
    @Mock
    private SysUserMapper userMapper;

    private AuthService authService;
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void setUp() {
        passwordEncoder = new BCryptPasswordEncoder();
        JwtService jwtService = new JwtService(new JwtProperties("yantu-dev-jwt-secret-20260626-32bytes", 120));
        authService = new AuthService(userMapper, passwordEncoder, jwtService);
    }

    @Test
    void registerCreatesStudentActiveUser() {
        when(userMapper.exists(any(Wrapper.class))).thenReturn(false);
        RegisterRequest request = new RegisterRequest("student", "Student123", "学生", "student@example.com");

        authService.register(request);

        ArgumentCaptor<SysUser> captor = ArgumentCaptor.forClass(SysUser.class);
        verify(userMapper).insert(captor.capture());
        SysUser saved = captor.getValue();
        assertThat(saved.getRole()).isEqualTo("STUDENT");
        assertThat(saved.getStatus()).isEqualTo("ACTIVE");
        assertThat(passwordEncoder.matches("Student123", saved.getPasswordHash())).isTrue();
    }

    @Test
    void registerRejectsDuplicateUsername() {
        when(userMapper.exists(any(Wrapper.class))).thenReturn(true);

        assertThatThrownBy(() -> authService.register(new RegisterRequest("student", "Student123", "学生", null)))
                .isInstanceOf(BusinessException.class)
                .hasMessage("用户名已存在");
    }

    @Test
    void loginUsesUnifiedFailureMessage() {
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(null);

        assertThatThrownBy(() -> authService.login(new LoginRequest("missing", "bad")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("用户名或密码错误");
    }

    @Test
    void loginRejectsDisabledUser() {
        SysUser user = new SysUser();
        user.setUsername("disabled");
        user.setPasswordHash(passwordEncoder.encode("Student123"));
        user.setStatus("DISABLED");
        when(userMapper.selectOne(any(Wrapper.class))).thenReturn(user);

        assertThatThrownBy(() -> authService.login(new LoginRequest("disabled", "Student123")))
                .isInstanceOf(BusinessException.class)
                .hasMessage("账号已禁用");
    }
}
