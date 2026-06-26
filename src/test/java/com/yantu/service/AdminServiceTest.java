package com.yantu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.yantu.dao.ResourceFileDao;
import com.yantu.dao.UserDao;
import com.yantu.dto.PageResult;
import com.yantu.entity.ResourceFile;
import com.yantu.entity.User;
import com.yantu.exception.ForbiddenException;
import com.yantu.exception.NotFoundException;
import com.yantu.exception.ValidationException;
import com.yantu.service.impl.AdminServiceImpl;
import java.sql.Connection;
import java.time.LocalDateTime;
import java.util.ArrayList;
import org.junit.jupiter.api.Test;

class AdminServiceTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 6, 26, 10, 0);

    @Test
    void listUsersPassesFiltersToDao() {
        FakeUserDao userDao = new FakeUserDao();
        AdminService service = new AdminServiceImpl(userDao, new FakeResourceFileDao(), () -> NOW);

        service.listUsers(1, 10, "alice", "ACTIVE");

        assertEquals("alice", userDao.lastKeyword);
        assertEquals("ACTIVE", userDao.lastStatus);
    }

    @Test
    void listUsersRejectsUnknownStatus() {
        AdminService service = new AdminServiceImpl(new FakeUserDao(), new FakeResourceFileDao(), () -> NOW);

        assertThrows(ValidationException.class,
                () -> service.listUsers(1, 10, null, "DELETED"));
    }

    @Test
    void updateUserStatusRejectsInvalidStatus() {
        AdminService service = new AdminServiceImpl(new FakeUserDao(), new FakeResourceFileDao(), () -> NOW);

        assertThrows(ValidationException.class,
                () -> service.updateUserStatus(1L, 2L, "FROZEN"));
    }

    @Test
    void updateUserStatusRejectsSelfDisable() {
        AdminService service = new AdminServiceImpl(new FakeUserDao(), new FakeResourceFileDao(), () -> NOW);

        assertThrows(ForbiddenException.class,
                () -> service.updateUserStatus(7L, 7L, "DISABLED"));
    }

    @Test
    void updateUserStatusRejectsMissingUser() {
        FakeUserDao userDao = new FakeUserDao();
        userDao.findByIdResult = null;
        AdminService service = new AdminServiceImpl(userDao, new FakeResourceFileDao(), () -> NOW);

        assertThrows(NotFoundException.class,
                () -> service.updateUserStatus(1L, 99L, "DISABLED"));
    }

    @Test
    void updateUserStatusAppliesChange() {
        FakeUserDao userDao = new FakeUserDao();
        User target = new User();
        target.setId(2L);
        target.setStatus("ACTIVE");
        userDao.findByIdResult = target;
        AdminService service = new AdminServiceImpl(userDao, new FakeResourceFileDao(), () -> NOW);

        service.updateUserStatus(1L, 2L, "DISABLED");

        assertEquals("DISABLED", userDao.updatedStatus);
        assertEquals(2L, userDao.updatedUserId);
        assertTrue(userDao.statusUpdated);
    }

    static final class FakeUserDao implements UserDao {
        String lastKeyword;
        String lastStatus;
        User findByIdResult = new User();
        boolean statusUpdated;
        Long updatedUserId;
        String updatedStatus;

        @Override
        public User findByUsername(String username) {
            return null;
        }

        @Override
        public User findById(Long id) {
            return findByIdResult;
        }

        @Override
        public long insert(User user) {
            return 0;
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
        public PageResult<User> findAdminPage(int page, int size, String keyword, String status) {
            lastKeyword = keyword;
            lastStatus = status;
            return new PageResult<>(new ArrayList<>(), page, size, 0);
        }

        @Override
        public boolean updateStatus(Long userId, String status) {
            updatedUserId = userId;
            updatedStatus = status;
            statusUpdated = true;
            return true;
        }
    }

    static final class FakeResourceFileDao implements ResourceFileDao {
        @Override
        public PageResult<ResourceFile> findApprovedPage(int page, int size, String keyword, String fileType) {
            return new PageResult<>(new ArrayList<>(), page, size, 0);
        }

        @Override
        public PageResult<ResourceFile> findByUploader(Long uploadUserId, int page, int size, String status) {
            return new PageResult<>(new ArrayList<>(), page, size, 0);
        }

        @Override
        public ResourceFile findById(Long id) {
            return null;
        }

        @Override
        public ResourceFile findByIdAndUploader(Long id, Long uploadUserId) {
            return null;
        }

        @Override
        public long insert(Connection conn, ResourceFile resourceFile) {
            return 0;
        }

        @Override
        public boolean deletePendingOrRejectedByIdAndUploader(Long id, Long uploadUserId) {
            return false;
        }

        @Override
        public boolean incrementDownloadCount(Long id) {
            return false;
        }
    }
}
