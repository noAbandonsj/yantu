package com.yantu.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.yantu.dao.UserDao;
import com.yantu.entity.User;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class InitialAdminBootstrapTest {

    @Test
    void skipsWhenUsernameMissing() {
        FakeUserDao userDao = new FakeUserDao();
        InitialAdminBootstrap.bootstrap(userDao, null, "Admin12345");
        assertTrue(userDao.inserted.isEmpty());
    }

    @Test
    void skipsWhenPasswordMissing() {
        FakeUserDao userDao = new FakeUserDao();
        InitialAdminBootstrap.bootstrap(userDao, "bootstrap-admin", "   ");
        assertTrue(userDao.inserted.isEmpty());
    }

    @Test
    void skipsWhenAdminAlreadyExists() {
        FakeUserDao userDao = new FakeUserDao();
        userDao.existing = new User();
        userDao.existing.setUsername("bootstrap-admin");
        InitialAdminBootstrap.bootstrap(userDao, "bootstrap-admin", "Admin12345");
        assertTrue(userDao.inserted.isEmpty());
    }

    @Test
    void createsAdminWithHashedPasswordWhenMissing() {
        FakeUserDao userDao = new FakeUserDao();
        InitialAdminBootstrap.bootstrap(userDao, "bootstrap-admin", "Admin12345");

        assertEquals(1, userDao.inserted.size());
        User admin = userDao.inserted.get(0);
        assertEquals("bootstrap-admin", admin.getUsername());
        assertEquals("ADMIN", admin.getRole());
        assertEquals("ACTIVE", admin.getStatus());
        assertNotNull(admin.getPasswordHash());
        assertTrue(admin.getPasswordHash().startsWith("$2a$"));
        assertNull(admin.getEmail());
    }

    static final class FakeUserDao implements UserDao {
        User existing;
        List<User> inserted = new ArrayList<>();

        @Override
        public User findByUsername(String username) {
            return existing != null && username != null && username.equals(existing.getUsername()) ? existing : null;
        }

        @Override
        public User findById(Long id) {
            return null;
        }

        @Override
        public long insert(User user) {
            inserted.add(user);
            return inserted.size();
        }

        @Override
        public void updateLastLoginTime(Long userId) {
        }

        @Override
        public void updateProfile(Long userId, String nickname, String email) {
        }

        @Override
        public void updatePasswordHash(Long userId, String passwordHash) {
        }

        @Override
        public boolean existsByEmail(String email) {
            return false;
        }

        @Override
        public com.yantu.dto.PageResult<User> findAdminPage(int page, int size, String keyword, String status) {
            return new com.yantu.dto.PageResult<>(new ArrayList<>(), page, size, 0);
        }

        @Override
        public boolean updateStatus(Long userId, String status) {
            return true;
        }
    }
}
