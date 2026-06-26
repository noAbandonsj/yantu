package com.yantu.dao;

import com.yantu.dto.PageResult;
import com.yantu.entity.User;

public interface UserDao {

    User findByUsername(String username);

    User findById(Long id);

    long insert(User user);

    void updateLastLoginTime(Long userId);

    void updateProfile(Long userId, String nickname, String email);

    void updatePasswordHash(Long userId, String passwordHash);

    boolean existsByEmail(String email);

    PageResult<User> findAdminPage(int page, int size, String keyword, String status);

    boolean updateStatus(Long userId, String status);
}
