package com.yantu.service.impl;

import com.yantu.dao.UserDao;
import com.yantu.dao.impl.UserDaoImpl;
import com.yantu.entity.User;
import com.yantu.exception.BusinessException;
import com.yantu.exception.NotFoundException;
import com.yantu.exception.ValidationException;
import com.yantu.service.UserService;
import com.yantu.util.PasswordUtil;
import com.yantu.util.ValidationUtil;

public class UserServiceImpl implements UserService {

    private final UserDao userDao = new UserDaoImpl();

    @Override
    public User getUserById(Long id) {
        User user = userDao.findById(id);
        if (user == null) {
            throw new NotFoundException("用户不存在");
        }
        return user;
    }

    @Override
    public void updateProfile(Long userId, String nickname, String email) {
        ValidationUtil.validateRequiredLength(nickname, "昵称", 1, 50);
        ValidationUtil.validateOptionalEmail(email);

        if (email != null && !email.isBlank()) {
            User existing = userDao.findById(userId);
            if (existing != null && !email.equals(existing.getEmail())) {
                if (userDao.existsByEmail(email)) {
                    throw new BusinessException("DUPLICATE_EMAIL", "邮箱已被使用");
                }
            }
        }

        userDao.updateProfile(userId, nickname.trim(),
                (email == null || email.isBlank()) ? null : email.trim());
    }

    @Override
    public void updatePassword(Long userId, String oldPassword, String newPassword, String confirmPassword) {
        if (oldPassword == null || oldPassword.isBlank()) {
            throw new ValidationException("请输入原密码");
        }
        ValidationUtil.validatePassword(newPassword);

        if (!newPassword.equals(confirmPassword)) {
            throw new ValidationException("两次输入的新密码不一致");
        }

        User user = userDao.findById(userId);
        if (user == null) {
            throw new NotFoundException("用户不存在");
        }

        if (!PasswordUtil.verify(oldPassword, user.getPasswordHash())) {
            throw new BusinessException("WRONG_PASSWORD", "原密码错误");
        }

        userDao.updatePasswordHash(userId, PasswordUtil.hash(newPassword));
    }
}
