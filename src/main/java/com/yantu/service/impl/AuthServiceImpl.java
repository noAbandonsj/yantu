package com.yantu.service.impl;

import com.yantu.dao.UserDao;
import com.yantu.dao.impl.UserDaoImpl;
import com.yantu.dto.LoginUserDTO;
import com.yantu.entity.User;
import com.yantu.exception.BusinessException;
import com.yantu.exception.ValidationException;
import com.yantu.service.AuthService;
import com.yantu.util.PasswordUtil;
import com.yantu.util.ValidationUtil;

public class AuthServiceImpl implements AuthService {

    private final UserDao userDao = new UserDaoImpl();

    @Override
    public LoginUserDTO register(String username, String password, String nickname, String email) {
        ValidationUtil.validateUsername(username);
        ValidationUtil.validatePassword(password);
        ValidationUtil.validateRequiredLength(nickname, "昵称", 1, 50);
        ValidationUtil.validateOptionalEmail(email);

        User existing = userDao.findByUsername(username);
        if (existing != null) {
            throw new BusinessException("DUPLICATE_USERNAME", "用户名已存在");
        }

        if (email != null && !email.isBlank() && userDao.existsByEmail(email)) {
            throw new BusinessException("DUPLICATE_EMAIL", "邮箱已被使用");
        }

        User user = new User();
        user.setUsername(username);
        user.setPasswordHash(PasswordUtil.hash(password));
        user.setNickname(nickname.trim());
        user.setEmail((email == null || email.isBlank()) ? null : email.trim());
        user.setRole("STUDENT");
        user.setStatus("ACTIVE");

        long userId = userDao.insert(user);

        return new LoginUserDTO(userId, user.getUsername(), user.getNickname(), user.getRole());
    }

    @Override
    public LoginUserDTO login(String username, String password) {
        if (username == null || username.isBlank() || password == null || password.isBlank()) {
            throw new ValidationException("用户名和密码不能为空");
        }

        User user = userDao.findByUsername(username.trim());
        if (user == null) {
            throw new BusinessException("LOGIN_FAILED", "用户名或密码错误");
        }

        if ("DISABLED".equals(user.getStatus())) {
            throw new BusinessException("USER_DISABLED", "账号已被禁用");
        }

        if (!PasswordUtil.verify(password, user.getPasswordHash())) {
            throw new BusinessException("LOGIN_FAILED", "用户名或密码错误");
        }

        userDao.updateLastLoginTime(user.getId());

        return new LoginUserDTO(user.getId(), user.getUsername(), user.getNickname(), user.getRole());
    }
}
