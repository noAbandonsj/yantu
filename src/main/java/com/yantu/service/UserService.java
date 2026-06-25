package com.yantu.service;

import com.yantu.entity.User;

public interface UserService {

    User getUserById(Long id);

    void updateProfile(Long userId, String nickname, String email);

    void updatePassword(Long userId, String oldPassword, String newPassword, String confirmPassword);
}
