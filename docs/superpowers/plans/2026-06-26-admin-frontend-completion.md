# Admin and Frontend Completion Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Add the admin module (Task 11) and complete the frontend (Task 12) for the Yantu Assistant JSP + Servlet + JDBC application.

**Architecture:** New `AdminService` sits between admin Servlets and the existing `UserDao` / `ResourceFileDao`. Admin Servlets render JSP pages or return Gson JSON. Authorization stays in the existing `AdminFilter` (`/admin/*`, `/api/admin/*`). Frontend completion adds component styles to the existing custom `common.css`; no Bootstrap is introduced.

**Tech Stack:** JDK 17, Maven WAR, Tomcat 10.1, Jakarta Servlet 6.0, JSP/JSTL, JDBC, HikariCP, MySQL 8.x, Gson, BCrypt, ECharts, custom CSS.

## Global Constraints

- Do not migrate to Spring Boot; do not introduce Vue/React or front-end separation.
- All SQL uses `PreparedStatement`; no string-concatenated user input into SQL.
- JSP files do not access JDBC or hold business logic.
- User-originated content rendered in JSP uses `<c:out>`.
- All POST/API mutations require CSRF (`_csrf` form field or `X-CSRF-Token` header).
- Client-provided `userId`, `role`, `status`, reviewer identity are never trusted; identity comes from `LOGIN_USER`.
- The database user table is `app_user`; the session key is `LOGIN_USER`; the JSON wrapper is `ApiResponse`.
- Run Maven with the workspace JDK 17: `$env:JAVA_HOME='E:\jsp\.tools\jdk17'` (PowerShell) before `mvn`.
- Commit only after `mvn test` passes (the last step of each backend task runs it).

## Existing Code To Reuse

- `WebUtil.requireLoginUser`, `parsePage`, `parseSize`, `writeJson`, `getRequestPath`.
- `ApiResponse.ok(...)`, `ApiResponse.fail(code, message)`.
- `PageResult<T>` with constructor `(items, page, size, total)`.
- `DateTimeUtil.now()` returns `LocalDateTime` in `Asia/Shanghai`.
- `ForbiddenException` (403), `NotFoundException` (404), `ValidationException` (400), `BusinessException(code, message, httpStatus)`.
- `CsrfFilter.ensureToken(request)` to seed the CSRF token for page forms.
- `JsonUtil.fromJson(json, class)` for reading JSON request bodies.
- `AdminFilter` already protects `/admin/*` and `/api/admin/*` (no filter change needed).

## File Structure

Backend (all under `src/main/java/com/yantu`):

- `service/AdminService.java` — interface with four methods.
- `service/impl/AdminServiceImpl.java` — business rules; depends on `UserDao`, `ResourceFileDao`, `Supplier<LocalDateTime>`.
- `dao/UserDao.java` — add `findAdminPage`, `updateStatus`.
- `dao/impl/UserDaoImpl.java` — implement the two new methods with private pagination helpers.
- `dao/ResourceFileDao.java` — add `findAdminPage`, `updateReviewStatus`.
- `dao/impl/ResourceFileDaoImpl.java` — implement the two new methods reusing existing helpers.
- `servlet/admin/AdminDashboardServlet.java` — `GET /admin/dashboard`.
- `servlet/admin/AdminUsersServlet.java` — `GET /admin/users`.
- `servlet/admin/AdminUserStatusServlet.java` — `POST /api/admin/users/status`.
- `servlet/admin/AdminResourcesServlet.java` — `GET /admin/resources`.
- `servlet/admin/AdminResourceStatusServlet.java` — `POST /api/admin/resources/status`.

Frontend (under `src/main/webapp`):

- `WEB-INF/views/admin/dashboard.jsp` — quick-entry cards.
- `WEB-INF/views/admin/users.jsp` — user table with filters and status toggle.
- `WEB-INF/views/admin/resources.jsp` — resource table with status filter and review actions.
- `static/js/admin.js` — Fetch calls for the two status APIs.
- `static/css/common.css` — add `btn`, `alert`, `table`, `form-control`, `card` component styles.

Test:

- `src/test/java/com/yantu/service/AdminServiceTest.java` — service rules with fake DAOs.

---

### Task 1: Admin User Management Service And DAO

**Files:**
- Modify: `src/main/java/com/yantu/dao/UserDao.java`
- Modify: `src/main/java/com/yantu/dao/impl/UserDaoImpl.java`
- Create: `src/main/java/com/yantu/service/AdminService.java`
- Create: `src/main/java/com/yantu/service/impl/AdminServiceImpl.java`
- Test: `src/test/java/com/yantu/service/AdminServiceTest.java`

**Interfaces:**
- Produces: `AdminService.listUsers(int, int, String, String)` returns `PageResult<User>`; `AdminService.updateUserStatus(Long adminId, Long userId, String status)` returns void.
- Produces: `UserDao.findAdminPage(int page, int size, String keyword, String status)` returns `PageResult<User>`; `UserDao.updateStatus(Long userId, String status)` returns boolean.

- [ ] **Step 1: Add DAO method signatures to `UserDao`**

Add two methods to `src/main/java/com/yantu/dao/UserDao.java` (after `existsByEmail`):

```java
    PageResult<User> findAdminPage(int page, int size, String keyword, String status);

    boolean updateStatus(Long userId, String status);
```

Add the import at the top of the file:

```java
import com.yantu.dto.PageResult;
```

- [ ] **Step 2: Write the failing service tests**

Create `src/test/java/com/yantu/service/AdminServiceTest.java`:

```java
package com.yantu.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
import java.util.List;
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

    private static final class FakeUserDao implements UserDao {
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

    private static final class FakeResourceFileDao implements ResourceFileDao {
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
```

- [ ] **Step 3: Run test to verify it fails**

Run (PowerShell, after setting `JAVA_HOME` to the workspace JDK 17):

```powershell
mvn -q test -Dtest=AdminServiceTest
```

Expected: compilation fails because `AdminService` and `AdminServiceImpl` do not exist.

- [ ] **Step 4: Add the `AdminService` interface**

Create `src/main/java/com/yantu/service/AdminService.java`:

```java
package com.yantu.service;

import com.yantu.dto.PageResult;
import com.yantu.entity.User;

public interface AdminService {

    PageResult<User> listUsers(int page, int size, String keyword, String status);

    void updateUserStatus(Long adminId, Long userId, String status);
}
```

- [ ] **Step 5: Add the `AdminServiceImpl` user methods**

Create `src/main/java/com/yantu/service/impl/AdminServiceImpl.java`:

```java
package com.yantu.service.impl;

import com.yantu.dao.ResourceFileDao;
import com.yantu.dao.UserDao;
import com.yantu.dao.impl.ResourceFileDaoImpl;
import com.yantu.dao.impl.UserDaoImpl;
import com.yantu.dto.PageResult;
import com.yantu.entity.User;
import com.yantu.exception.ForbiddenException;
import com.yantu.exception.NotFoundException;
import com.yantu.exception.ValidationException;
import com.yantu.service.AdminService;
import com.yantu.util.DateTimeUtil;
import java.time.LocalDateTime;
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

    private String normalizeStatus(String status) {
        if (status == null) {
            return null;
        }
        String trimmed = status.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
```

- [ ] **Step 6: Run test to verify it passes**

Run:

```powershell
mvn -q test -Dtest=AdminServiceTest
```

Expected: 6 tests pass, 0 failures.

- [ ] **Step 7: Implement `UserDaoImpl` admin methods**

Add these imports to `src/main/java/com/yantu/dao/impl/UserDaoImpl.java`:

```java
import com.yantu.dto.PageResult;
import java.util.ArrayList;
import java.util.List;
```

Add the two methods (after `existsByEmail`, before `mapRow`):

```java
    @Override
    public PageResult<User> findAdminPage(int page, int size, String keyword, String status) {
        List<Object> params = new ArrayList<>();
        StringBuilder where = new StringBuilder("WHERE 1=1");
        if (keyword != null && !keyword.isBlank()) {
            where.append(" AND (username LIKE ? OR nickname LIKE ? OR email LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (status != null && !status.isBlank()) {
            where.append(" AND status = ?");
            params.add(status.trim());
        }
        long total = countAdmin(where.toString(), params);
        List<User> items = findAdminPage(where.toString(), params, page, size);
        return new PageResult<>(items, page, size, total);
    }

    @Override
    public boolean updateStatus(Long userId, String status) {
        String sql = "UPDATE app_user SET status = ? WHERE id = ?";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setLong(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("更新用户状态失败", e);
        }
    }

    private long countAdmin(String whereClause, List<Object> params) {
        String sql = "SELECT COUNT(*) FROM app_user " + whereClause;
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getLong(1) : 0L;
            }
        } catch (SQLException e) {
            throw new RuntimeException("统计用户数量失败", e);
        }
    }

    private List<User> findAdminPage(String whereClause, List<Object> params, int page, int size) {
        List<User> items = new ArrayList<>();
        String sql = "SELECT id, username, nickname, email, role, status, "
                + "last_login_time, create_time, update_time FROM app_user "
                + whereClause + " ORDER BY create_time DESC LIMIT ? OFFSET ?";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bind(ps, params);
            ps.setInt(params.size() + 1, size);
            ps.setInt(params.size() + 2, (page - 1) * size);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    items.add(mapAdminRow(rs));
                }
            }
        } catch (SQLException e) {
            throw new RuntimeException("查询用户列表失败", e);
        }
        return items;
    }

    private void bind(PreparedStatement ps, List<Object> params) throws SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    private User mapAdminRow(ResultSet rs) throws SQLException {
        User user = new User();
        user.setId(rs.getLong("id"));
        user.setUsername(rs.getString("username"));
        user.setNickname(rs.getString("nickname"));
        user.setEmail(rs.getString("email"));
        user.setRole(rs.getString("role"));
        user.setStatus(rs.getString("status"));
        Timestamp lastLogin = rs.getTimestamp("last_login_time");
        if (lastLogin != null) {
            user.setLastLoginTime(lastLogin.toLocalDateTime());
        }
        user.setCreateTime(rs.getTimestamp("create_time").toLocalDateTime());
        user.setUpdateTime(rs.getTimestamp("update_time").toLocalDateTime());
        return user;
    }
```

- [ ] **Step 8: Run full test suite**

Run:

```powershell
mvn -q test
```

Expected: all tests pass (existing 49 plus the 6 new `AdminServiceTest` tests).

- [ ] **Step 9: Commit**

```powershell
git add src/main/java/com/yantu/dao/UserDao.java src/main/java/com/yantu/dao/impl/UserDaoImpl.java src/main/java/com/yantu/service/AdminService.java src/main/java/com/yantu/service/impl/AdminServiceImpl.java src/test/java/com/yantu/service/AdminServiceTest.java
git commit -m "feat(admin): add user management service and dao"
```

---

### Task 2: Admin Resource Review Service And DAO

**Files:**
- Modify: `src/main/java/com/yantu/dao/ResourceFileDao.java`
- Modify: `src/main/java/com/yantu/dao/impl/ResourceFileDaoImpl.java`
- Modify: `src/main/java/com/yantu/service/AdminService.java`
- Modify: `src/main/java/com/yantu/service/impl/AdminServiceImpl.java`
- Modify: `src/test/java/com/yantu/service/AdminServiceTest.java`

**Interfaces:**
- Produces: `AdminService.listResources(int, int, String)` returns `PageResult<ResourceFile>`; `AdminService.reviewResource(Long adminId, Long resourceId, String status, String rejectReason)` returns void.
- Produces: `ResourceFileDao.findAdminPage(int page, int size, String status)` returns `PageResult<ResourceFile>`; `ResourceFileDao.updateReviewStatus(Long id, String status, String rejectReason, Long reviewUserId, LocalDateTime reviewTime)` returns boolean.
- Consumes: `ResourceFileDao.findById(Long)` (already exists) to read current status.

- [ ] **Step 1: Add DAO method signatures to `ResourceFileDao`**

Add two methods to `src/main/java/com/yantu/dao/ResourceFileDao.java` (after `incrementDownloadCount`):

```java
    PageResult<ResourceFile> findAdminPage(int page, int size, String status);

    boolean updateReviewStatus(Long id, String status, String rejectReason, Long reviewUserId,
                               java.time.LocalDateTime reviewTime);
```

- [ ] **Step 2: Write the failing service tests**

Add these imports to `src/test/java/com/yantu/service/AdminServiceTest.java`:

```java
import java.util.List;
```

Add a `FakeResourceFileDao` field to track resource state by replacing the existing `FakeResourceFileDao` inner class with this version that records review data:

```java
    private static final class FakeResourceFileDao implements ResourceFileDao {
        ResourceFile findByIdResult;
        Long updatedResourceId;
        String updatedStatus;
        String updatedRejectReason;
        Long updatedReviewUserId;
        LocalDateTime updatedReviewTime;
        String lastListStatus;
        boolean reviewUpdated;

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
            return findByIdResult;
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

        @Override
        public PageResult<ResourceFile> findAdminPage(int page, int size, String status) {
            lastListStatus = status;
            return new PageResult<>(new ArrayList<>(), page, size, 0);
        }

        @Override
        public boolean updateReviewStatus(Long id, String status, String rejectReason,
                                          Long reviewUserId, LocalDateTime reviewTime) {
            updatedResourceId = id;
            updatedStatus = status;
            updatedRejectReason = rejectReason;
            updatedReviewUserId = reviewUserId;
            updatedReviewTime = reviewTime;
            reviewUpdated = true;
            return true;
        }
    }
```

Add these test methods to `AdminServiceTest`:

```java
    @Test
    void listResourcesPassesStatusFilter() {
        FakeResourceFileDao resourceFileDao = new FakeResourceFileDao();
        AdminService service = new AdminServiceImpl(new FakeUserDao(), resourceFileDao, () -> NOW);

        service.listResources(1, 10, "PENDING");

        assertEquals("PENDING", resourceFileDao.lastListStatus);
    }

    @Test
    void reviewResourceApprovesPending() {
        FakeResourceFileDao resourceFileDao = new FakeResourceFileDao();
        resourceFileDao.findByIdResult = resource(3L, "PENDING");
        AdminService service = new AdminServiceImpl(new FakeUserDao(), resourceFileDao, () -> NOW);

        service.reviewResource(1L, 3L, "APPROVED", null);

        assertEquals("APPROVED", resourceFileDao.updatedStatus);
        assertEquals(1L, resourceFileDao.updatedReviewUserId);
        assertEquals(NOW, resourceFileDao.updatedReviewTime);
        assertTrue(resourceFileDao.reviewUpdated);
    }

    @Test
    void reviewResourceRejectsPendingWithReason() {
        FakeResourceFileDao resourceFileDao = new FakeResourceFileDao();
        resourceFileDao.findByIdResult = resource(3L, "PENDING");
        AdminService service = new AdminServiceImpl(new FakeUserDao(), resourceFileDao, () -> NOW);

        service.reviewResource(1L, 3L, "REJECTED", "资料不清晰");

        assertEquals("REJECTED", resourceFileDao.updatedStatus);
        assertEquals("资料不清晰", resourceFileDao.updatedRejectReason);
    }

    @Test
    void reviewResourceRequiresReasonWhenRejecting() {
        FakeResourceFileDao resourceFileDao = new FakeResourceFileDao();
        resourceFileDao.findByIdResult = resource(3L, "PENDING");
        AdminService service = new AdminServiceImpl(new FakeUserDao(), resourceFileDao, () -> NOW);

        assertThrows(ValidationException.class,
                () -> service.reviewResource(1L, 3L, "REJECTED", "  "));
    }

    @Test
    void reviewResourceRejectsInvalidTransition() {
        FakeResourceFileDao resourceFileDao = new FakeResourceFileDao();
        resourceFileDao.findByIdResult = resource(3L, "REJECTED");
        AdminService service = new AdminServiceImpl(new FakeUserDao(), resourceFileDao, () -> NOW);

        assertThrows(com.yantu.exception.BusinessException.class,
                () -> service.reviewResource(1L, 3L, "APPROVED", null));
    }

    @Test
    void reviewResourceRejectsMissingResource() {
        FakeResourceFileDao resourceFileDao = new FakeResourceFileDao();
        resourceFileDao.findByIdResult = null;
        AdminService service = new AdminServiceImpl(new FakeUserDao(), resourceFileDao, () -> NOW);

        assertThrows(NotFoundException.class,
                () -> service.reviewResource(1L, 9L, "APPROVED", null));
    }

    private static ResourceFile resource(Long id, String status) {
        ResourceFile resource = new ResourceFile();
        resource.setId(id);
        resource.setStatus(status);
        return resource;
    }
```

- [ ] **Step 3: Run test to verify it fails**

Run:

```powershell
mvn -q test -Dtest=AdminServiceTest
```

Expected: compilation fails because `AdminService.listResources` / `reviewResource` and `ResourceFileDao.findAdminPage` / `updateReviewStatus` do not exist.

- [ ] **Step 4: Add resource methods to `AdminService`**

Append to `src/main/java/com/yantu/service/AdminService.java` (add the import for `ResourceFile` and `PageResult` is already imported):

```java
import com.yantu.entity.ResourceFile;
```

Add the two method signatures:

```java
    PageResult<ResourceFile> listResources(int page, int size, String status);

    void reviewResource(Long adminId, Long resourceId, String status, String rejectReason);
```

- [ ] **Step 5: Add resource methods to `AdminServiceImpl`**

Add these imports to `src/main/java/com/yantu/service/impl/AdminServiceImpl.java`:

```java
import com.yantu.entity.ResourceFile;
import com.yantu.exception.BusinessException;
import java.util.Map;
```

Add the two implementations (after `updateUserStatus`):

```java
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
        if (allowed == null || !java.util.Arrays.asList(allowed.split("\\|")).contains(status)) {
            throw new BusinessException("INVALID_STATUS",
                    "资料当前状态不允许该操作", 409);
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
```

- [ ] **Step 6: Run test to verify it passes**

Run:

```powershell
mvn -q test -Dtest=AdminServiceTest
```

Expected: 12 tests pass (6 from Task 1 plus 6 new), 0 failures.

- [ ] **Step 7: Implement `ResourceFileDaoImpl` admin methods**

Add this import to `src/main/java/com/yantu/dao/impl/ResourceFileDaoImpl.java`:

```java
import java.time.LocalDateTime;
```

Add the two methods (after `incrementDownloadCount`, before the private `findPage` helper):

```java
    @Override
    public PageResult<ResourceFile> findAdminPage(int page, int size, String status) {
        List<Object> params = new ArrayList<>();
        StringBuilder where = new StringBuilder("WHERE 1=1");
        if (status != null && !status.isBlank()) {
            where.append(" AND status = ?");
            params.add(status.trim());
        }
        long total = count(where.toString(), params);
        List<ResourceFile> items = findPage(where.toString(), params, page, size);
        return new PageResult<>(items, page, size, total);
    }

    @Override
    public boolean updateReviewStatus(Long id, String status, String rejectReason,
                                      Long reviewUserId, LocalDateTime reviewTime) {
        String sql = "UPDATE resource_file SET status = ?, reject_reason = ?, "
                + "review_user_id = ?, review_time = ? WHERE id = ?";
        try (Connection conn = DbUtil.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, rejectReason);
            ps.setLong(3, reviewUserId);
            ps.setTimestamp(4, Timestamp.valueOf(reviewTime));
            ps.setLong(5, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new RuntimeException("更新资料审核状态失败", e);
        }
    }
```

- [ ] **Step 8: Run full test suite**

Run:

```powershell
mvn -q test
```

Expected: all tests pass (61 total: existing 49 plus 12 `AdminServiceTest`).

- [ ] **Step 9: Commit**

```powershell
git add src/main/java/com/yantu/dao/ResourceFileDao.java src/main/java/com/yantu/dao/impl/ResourceFileDaoImpl.java src/main/java/com/yantu/service/AdminService.java src/main/java/com/yantu/service/impl/AdminServiceImpl.java src/test/java/com/yantu/service/AdminServiceTest.java
git commit -m "feat(admin): add resource review service and dao"
```

---

### Task 3: Admin Page Servlets And JSPs

**Files:**
- Create: `src/main/java/com/yantu/servlet/admin/AdminDashboardServlet.java`
- Create: `src/main/java/com/yantu/servlet/admin/AdminUsersServlet.java`
- Create: `src/main/java/com/yantu/servlet/admin/AdminResourcesServlet.java`
- Create: `src/main/webapp/WEB-INF/views/admin/dashboard.jsp`
- Create: `src/main/webapp/WEB-INF/views/admin/users.jsp`
- Create: `src/main/webapp/WEB-INF/views/admin/resources.jsp`

**Interfaces:**
- Consumes: `AdminService.listUsers`, `AdminService.listResources` (from Task 1 and Task 2).
- Produces: `GET /admin/dashboard`, `GET /admin/users`, `GET /admin/resources` page routes that forward to admin JSPs.

- [ ] **Step 1: Create `AdminDashboardServlet`**

Create `src/main/java/com/yantu/servlet/admin/AdminDashboardServlet.java`:

```java
package com.yantu.servlet.admin;

import com.yantu.dto.LoginUserDTO;
import com.yantu.filter.CsrfFilter;
import com.yantu.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(urlPatterns = {"/admin/dashboard"})
public class AdminDashboardServlet extends HttpServlet {
    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        request.setAttribute("loginUser", loginUser);
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/admin/dashboard.jsp").forward(request, response);
    }
}
```

- [ ] **Step 2: Create `AdminUsersServlet`**

Create `src/main/java/com/yantu/servlet/admin/AdminUsersServlet.java`:

```java
package com.yantu.servlet.admin;

import com.yantu.dto.LoginUserDTO;
import com.yantu.dto.PageResult;
import com.yantu.entity.User;
import com.yantu.filter.CsrfFilter;
import com.yantu.service.AdminService;
import com.yantu.service.impl.AdminServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(urlPatterns = {"/admin/users"})
public class AdminUsersServlet extends HttpServlet {
    private final AdminService adminService;

    public AdminUsersServlet() {
        this(new AdminServiceImpl());
    }

    AdminUsersServlet(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        int page = WebUtil.parsePage(request);
        int size = WebUtil.parseSize(request);
        String keyword = request.getParameter("keyword");
        String status = request.getParameter("status");
        PageResult<User> pageResult = adminService.listUsers(page, size, keyword, status);
        request.setAttribute("loginUser", loginUser);
        request.setAttribute("pageResult", pageResult);
        request.setAttribute("keyword", keyword);
        request.setAttribute("status", status);
        request.setAttribute("success", request.getParameter("success"));
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/admin/users.jsp").forward(request, response);
    }
}
```

- [ ] **Step 3: Create `AdminResourcesServlet`**

Create `src/main/java/com/yantu/servlet/admin/AdminResourcesServlet.java`:

```java
package com.yantu.servlet.admin;

import com.yantu.dto.LoginUserDTO;
import com.yantu.dto.PageResult;
import com.yantu.entity.ResourceFile;
import com.yantu.filter.CsrfFilter;
import com.yantu.service.AdminService;
import com.yantu.service.impl.AdminServiceImpl;
import com.yantu.util.WebUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

@WebServlet(urlPatterns = {"/admin/resources"})
public class AdminResourcesServlet extends HttpServlet {
    private final AdminService adminService;

    public AdminResourcesServlet() {
        this(new AdminServiceImpl());
    }

    AdminResourcesServlet(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        int page = WebUtil.parsePage(request);
        int size = WebUtil.parseSize(request);
        String status = request.getParameter("status");
        PageResult<ResourceFile> pageResult = adminService.listResources(page, size, status);
        request.setAttribute("loginUser", loginUser);
        request.setAttribute("pageResult", pageResult);
        request.setAttribute("status", status);
        request.setAttribute("success", request.getParameter("success"));
        CsrfFilter.ensureToken(request);
        request.getRequestDispatcher("/WEB-INF/views/admin/resources.jsp").forward(request, response);
    }
}
```

- [ ] **Step 4: Create `admin/dashboard.jsp`**

Create `src/main/webapp/WEB-INF/views/admin/dashboard.jsp`:

```jsp
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="管理后台 - 研途助手" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/sidebar.jspf" %>

<div class="page-heading">
    <div>
        <h2>管理后台</h2>
        <p>用户与资料管理入口。</p>
    </div>
</div>

<div class="admin-cards">
    <a class="card" href="${ctx}/admin/users">
        <h3>用户管理</h3>
        <p>查看用户、启用或禁用账号。</p>
    </a>
    <a class="card" href="${ctx}/admin/resources">
        <h3>资料审核</h3>
        <p>审核、拒绝或下架学习资料。</p>
    </a>
    <a class="card" href="${ctx}/dashboard">
        <h3>返回前台</h3>
        <p>回到普通用户首页。</p>
    </a>
</div>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
```

- [ ] **Step 5: Create `admin/users.jsp`**

Create `src/main/webapp/WEB-INF/views/admin/users.jsp`:

```jsp
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="用户管理 - 研途助手" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/sidebar.jspf" %>

<div class="page-heading">
    <div>
        <h2>用户管理</h2>
        <p>按关键词和状态筛选用户。</p>
    </div>
</div>

<c:if test="${not empty success}">
    <div class="alert alert-success">操作成功</div>
</c:if>

<form class="filter-bar" method="get" action="${ctx}/admin/users">
    <input class="form-control" type="text" name="keyword" value="<c:out value='${keyword}' />" placeholder="用户名、昵称或邮箱">
    <select class="form-control" name="status">
        <option value="">全部状态</option>
        <option value="ACTIVE" ${status == 'ACTIVE' ? 'selected' : ''}>正常</option>
        <option value="DISABLED" ${status == 'DISABLED' ? 'selected' : ''}>禁用</option>
    </select>
    <button class="btn" type="submit">筛选</button>
</form>

<table class="table">
    <thead>
        <tr>
            <th>ID</th>
            <th>用户名</th>
            <th>昵称</th>
            <th>邮箱</th>
            <th>角色</th>
            <th>状态</th>
            <th>操作</th>
        </tr>
    </thead>
    <tbody>
        <c:forEach items="${pageResult.items}" var="user">
            <tr data-user-id="${user.id}">
                <td><c:out value="${user.id}" /></td>
                <td><c:out value="${user.username}" /></td>
                <td><c:out value="${user.nickname}" /></td>
                <td><c:out value="${user.email}" /></td>
                <td><c:out value="${user.role}" /></td>
                <td><c:out value="${user.status}" /></td>
                <td>
                    <c:choose>
                        <c:when test="${user.id == loginUser.id}">
                            <button class="btn btn-sm" disabled title="不能禁用自己的账号">当前账号</button>
                        </c:when>
                        <c:when test="${user.status == 'ACTIVE'}">
                            <button class="btn btn-sm btn-danger" data-action="DISABLED" data-id="${user.id}">禁用</button>
                        </c:when>
                        <c:otherwise>
                            <button class="btn btn-sm btn-primary" data-action="ACTIVE" data-id="${user.id}">启用</button>
                        </c:otherwise>
                    </c:choose>
                </td>
            </tr>
        </c:forEach>
    </tbody>
</table>
<c:if test="${empty pageResult.items}">
    <div class="empty-state">暂无用户</div>
</c:if>

<%@ include file="/WEB-INF/views/common/pagination.jspf" %>
<script src="${ctx}/static/js/admin.js"></script>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
```

- [ ] **Step 6: Create `admin/resources.jsp`**

Create `src/main/webapp/WEB-INF/views/admin/resources.jsp`:

```jsp
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="pageTitle" value="资料审核 - 研途助手" />
<%@ include file="/WEB-INF/views/common/header.jspf" %>
<%@ include file="/WEB-INF/views/common/sidebar.jspf" %>

<div class="page-heading">
    <div>
        <h2>资料审核</h2>
        <p>审核、拒绝或下架用户上传的资料。</p>
    </div>
</div>

<c:if test="${not empty success}">
    <div class="alert alert-success">操作成功</div>
</c:if>

<form class="filter-bar" method="get" action="${ctx}/admin/resources">
    <select class="form-control" name="status">
        <option value="">全部状态</option>
        <option value="PENDING" ${status == 'PENDING' ? 'selected' : ''}>待审核</option>
        <option value="APPROVED" ${status == 'APPROVED' ? 'selected' : ''}>已通过</option>
        <option value="REJECTED" ${status == 'REJECTED' ? 'selected' : ''}>已拒绝</option>
        <option value="OFFLINE" ${status == 'OFFLINE' ? 'selected' : ''}>已下架</option>
    </select>
    <button class="btn" type="submit">筛选</button>
</form>

<table class="table">
    <thead>
        <tr>
            <th>ID</th>
            <th>标题</th>
            <th>类型</th>
            <th>上传者</th>
            <th>状态</th>
            <th>拒绝原因</th>
            <th>操作</th>
        </tr>
    </thead>
    <tbody>
        <c:forEach items="${pageResult.items}" var="resource">
            <tr>
                <td><c:out value="${resource.id}" /></td>
                <td><c:out value="${resource.title}" /></td>
                <td><c:out value="${resource.fileType}" /></td>
                <td><c:out value="${resource.uploadUserId}" /></td>
                <td><c:out value="${resource.status}" /></td>
                <td><c:out value="${resource.rejectReason}" /></td>
                <td>
                    <c:if test="${resource.status == 'PENDING'}">
                        <button class="btn btn-sm btn-primary" data-action="APPROVED" data-id="${resource.id}">通过</button>
                        <button class="btn btn-sm btn-danger" data-action="REJECTED" data-id="${resource.id}">拒绝</button>
                    </c:if>
                    <c:if test="${resource.status == 'APPROVED'}">
                        <button class="btn btn-sm btn-danger" data-action="OFFLINE" data-id="${resource.id}">下架</button>
                    </c:if>
                </td>
            </tr>
        </c:forEach>
    </tbody>
</table>
<c:if test="${empty pageResult.items}">
    <div class="empty-state">暂无资料</div>
</c:if>

<%@ include file="/WEB-INF/views/common/pagination.jspf" %>
<script src="${ctx}/static/js/admin.js"></script>

<%@ include file="/WEB-INF/views/common/footer.jspf" %>
```

- [ ] **Step 7: Verify compilation**

Run:

```powershell
mvn -q test
```

Expected: all tests pass (compiles the new servlets; tests unchanged).

- [ ] **Step 8: Commit**

```powershell
git add src/main/java/com/yantu/servlet/admin src/main/webapp/WEB-INF/views/admin
git commit -m "feat(admin): add dashboard users and resources pages"
```

---

### Task 4: Admin Status API Servlets And admin.js

**Files:**
- Modify: `src/main/java/com/yantu/util/JsonUtil.java`
- Create: `src/main/java/com/yantu/servlet/admin/AdminUserStatusServlet.java`
- Create: `src/main/java/com/yantu/servlet/admin/AdminResourceStatusServlet.java`
- Create: `src/main/webapp/static/js/admin.js`

**Interfaces:**
- Consumes: `AdminService.updateUserStatus(Long adminId, Long userId, String status)` and `AdminService.reviewResource(Long adminId, Long resourceId, String status, String rejectReason)`.
- Produces: `POST /api/admin/users/status` and `POST /api/admin/resources/status` returning `ApiResponse`.

- [ ] **Step 1: Add a `Reader` overload to `JsonUtil`**

The admin APIs read JSON request bodies via `request.getReader()`. The existing `JsonUtil.fromJson(String, Class)` only accepts a `String`. Add a `Reader` overload to `src/main/java/com/yantu/util/JsonUtil.java` (after the existing `fromJson`):

```java
    public static <T> T fromJson(java.io.Reader reader, Class<T> type) {
        return GSON.fromJson(reader, type);
    }
```

- [ ] **Step 2: Create `AdminUserStatusServlet`**

Create `src/main/java/com/yantu/servlet/admin/AdminUserStatusServlet.java`:

```java
package com.yantu.servlet.admin;

import com.yantu.dto.ApiResponse;
import com.yantu.dto.LoginUserDTO;
import com.yantu.service.AdminService;
import com.yantu.service.impl.AdminServiceImpl;
import com.yantu.util.JsonUtil;
import com.yantu.util.WebUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

@WebServlet(urlPatterns = {"/api/admin/users/status"})
public class AdminUserStatusServlet extends HttpServlet {
    private final AdminService adminService;

    public AdminUserStatusServlet() {
        this(new AdminServiceImpl());
    }

    AdminUserStatusServlet(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        Map<?, ?> body = JsonUtil.fromJson(request.getReader(), Map.class);
        if (body == null) {
            WebUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    ApiResponse.fail("VALIDATION_ERROR", "请求体不能为空"));
            return;
        }
        Long userId = parseLong(body.get("id"));
        String status = parseString(body.get("status"));
        if (userId == null || status == null) {
            WebUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    ApiResponse.fail("VALIDATION_ERROR", "id 和 status 不能为空"));
            return;
        }
        adminService.updateUserStatus(loginUser.getId(), userId, status);
        WebUtil.writeJson(response, HttpServletResponse.SC_OK, ApiResponse.ok("用户状态已更新", null));
    }

    private Long parseLong(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return Long.parseLong(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String parseString(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }
}
```

- [ ] **Step 3: Create `AdminResourceStatusServlet`**

Create `src/main/java/com/yantu/servlet/admin/AdminResourceStatusServlet.java`:

```java
package com.yantu.servlet.admin;

import com.yantu.dto.ApiResponse;
import com.yantu.dto.LoginUserDTO;
import com.yantu.service.AdminService;
import com.yantu.service.impl.AdminServiceImpl;
import com.yantu.util.JsonUtil;
import com.yantu.util.WebUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

@WebServlet(urlPatterns = {"/api/admin/resources/status"})
public class AdminResourceStatusServlet extends HttpServlet {
    private final AdminService adminService;

    public AdminResourceStatusServlet() {
        this(new AdminServiceImpl());
    }

    AdminResourceStatusServlet(AdminService adminService) {
        this.adminService = adminService;
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        LoginUserDTO loginUser = WebUtil.requireLoginUser(request);
        Map<?, ?> body = JsonUtil.fromJson(request.getReader(), Map.class);
        if (body == null) {
            WebUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    ApiResponse.fail("VALIDATION_ERROR", "请求体不能为空"));
            return;
        }
        Long resourceId = parseLong(body.get("id"));
        String status = parseString(body.get("status"));
        String rejectReason = parseString(body.get("rejectReason"));
        if (resourceId == null || status == null) {
            WebUtil.writeJson(response, HttpServletResponse.SC_BAD_REQUEST,
                    ApiResponse.fail("VALIDATION_ERROR", "id 和 status 不能为空"));
            return;
        }
        adminService.reviewResource(loginUser.getId(), resourceId, status, rejectReason);
        WebUtil.writeJson(response, HttpServletResponse.SC_OK, ApiResponse.ok("资料状态已更新", null));
    }

    private Long parseLong(Object value) {
        if (value == null) {
            return null;
        }
        try {
            return Long.parseLong(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private String parseString(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? null : text;
    }
}
```

- [ ] **Step 4: Create `admin.js`**

Create `src/main/webapp/static/js/admin.js`:

```javascript
(function () {
  function showError(message) {
    alert(message || '操作失败');
  }

  async function postStatus(path, payload, redirectPath) {
    try {
      await requestJson(path, {
        method: 'POST',
        body: JSON.stringify(payload)
      });
      location.href = `${window.APP_CONTEXT}${redirectPath}?success=1`;
    } catch (error) {
      showError(error.message);
    }
  }

  document.addEventListener('click', function (event) {
    const button = event.target.closest('[data-action][data-id]');
    if (!button) {
      return;
    }
    const id = button.getAttribute('data-id');
    const action = button.getAttribute('data-action');

    if (button.closest('table').classList.contains('user-table')) {
      postStatus('/api/admin/users/status', { id: Number(id), status: action }, '/admin/users');
      return;
    }

    let rejectReason = null;
    if (action === 'REJECTED') {
      rejectReason = prompt('请输入拒绝原因');
      if (!rejectReason || !rejectReason.trim()) {
        return;
      }
    }
    postStatus('/api/admin/resources/status',
      { id: Number(id), status: action, rejectReason: rejectReason },
      '/admin/resources');
  });
})();
```

- [ ] **Step 5: Mark the user table for `admin.js`**

Edit `src/main/webapp/WEB-INF/views/admin/users.jsp`. Change the opening `<table class="table">` line to:

```jsp
<table class="table user-table">
```

This lets `admin.js` distinguish the user table from the resource table (both already load `admin.js`).

- [ ] **Step 6: Verify compilation**

Run:

```powershell
mvn -q test
```

Expected: all tests pass.

- [ ] **Step 7: Commit**

```powershell
git add src/main/java/com/yantu/util/JsonUtil.java src/main/java/com/yantu/servlet/admin/AdminUserStatusServlet.java src/main/java/com/yantu/servlet/admin/AdminResourceStatusServlet.java src/main/webapp/static/js/admin.js src/main/webapp/WEB-INF/views/admin/users.jsp
git commit -m "feat(admin): add user and resource status apis"
```

---

### Task 5: Frontend Completion And Component Styles

**Files:**
- Modify: `src/main/webapp/static/css/common.css`
- Modify: `src/main/webapp/WEB-INF/views/common/sidebar.jspf` (verify only)

This task has no automated tests; verification is a build plus a static audit.

- [ ] **Step 1: Append component styles to `common.css`**

Append the following to the end of `src/main/webapp/static/css/common.css`:

```css

/* ---- Component styles (Bootstrap-like class names used across JSPs) ---- */
.btn {
    display: inline-block;
    padding: 8px 16px;
    border: 1px solid var(--line);
    border-radius: 6px;
    background: var(--panel);
    color: var(--text);
    cursor: pointer;
    text-decoration: none;
    font-size: 14px;
}
.btn:hover {
    border-color: var(--primary);
}
.btn:disabled {
    opacity: 0.6;
    cursor: not-allowed;
}
.btn-primary {
    background: var(--primary);
    border-color: var(--primary);
    color: #fff;
}
.btn-primary:hover {
    opacity: 0.9;
}
.btn-danger {
    background: #e5484d;
    border-color: #e5484d;
    color: #fff;
}
.btn-danger:hover {
    opacity: 0.9;
}
.btn-sm {
    padding: 4px 10px;
    font-size: 13px;
}

.alert {
    padding: 12px 16px;
    border-radius: 6px;
    margin-bottom: 16px;
    border: 1px solid var(--line);
}
.alert-success {
    background: #e6f6ec;
    border-color: #bfe6cd;
    color: #1a7d3a;
}
.alert-danger {
    background: #fdecec;
    border-color: #f5c2c2;
    color: #b42318;
}

.form-control {
    padding: 9px 10px;
    border: 1px solid var(--line);
    border-radius: 6px;
    background: var(--panel);
    color: var(--text);
}

.table {
    width: 100%;
    border-collapse: collapse;
    background: var(--panel);
    border: 1px solid var(--line);
    border-radius: 8px;
    overflow: hidden;
}
.table th,
.table td {
    padding: 10px 12px;
    text-align: left;
    border-bottom: 1px solid var(--line);
}
.table thead th {
    background: #f0f3f9;
    color: var(--muted);
    font-weight: 600;
}
.table tbody tr:last-child td {
    border-bottom: none;
}

.card {
    display: block;
    padding: 20px;
    background: var(--panel);
    border: 1px solid var(--line);
    border-radius: 8px;
    color: var(--text);
}
.card h3 {
    margin: 0 0 6px;
}
.card p {
    margin: 0;
    color: var(--muted);
}
.card:hover {
    border-color: var(--primary);
}

.admin-cards {
    display: grid;
    grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
    gap: 16px;
}
```

- [ ] **Step 2: Verify sidebar navigation is complete**

Open `src/main/webapp/WEB-INF/views/common/sidebar.jspf`. Confirm it already links to dashboard, plans, timer, checkin, wrong-questions, resources, resources/mine, stats, and admin/dashboard (admin link guarded by `${sessionScope.LOGIN_USER.role == 'ADMIN'}`). No change is expected; if a link is missing, add it following the existing `<a>` pattern. The file from the current codebase already contains all nine links, so this step is a no-op verification.

- [ ] **Step 3: Audit CSRF and `<c:out>` usage**

Search the `src/main/webapp/WEB-INF/views` tree. Every `<form method="post">` must contain `<input type="hidden" name="_csrf" value="${sessionScope.CSRF_TOKEN}">`. Every rendering of user-originated text must use `<c:out>`. Run:

```bash
grep -rn "method=\"post\"" src/main/webapp/WEB-INF/views
grep -rn "_csrf" src/main/webapp/WEB-INF/views
```

Expected: every `method="post"` form has a matching `_csrf` hidden input in the same form. The new admin JSPs use Fetch via `admin.js` (which sends `X-CSRF-Token` through `api.js`), so they have no form posts to audit. Fix any missing `_csrf` input found in existing forms by mirroring the logout form in `header.jspf`.

- [ ] **Step 4: Verify build**

Run:

```powershell
mvn -q test
```

Expected: all tests pass.

- [ ] **Step 5: Commit**

```powershell
git add src/main/webapp/static/css/common.css src/main/webapp/WEB-INF/views
git commit -m "feat(ui): complete component styles and navigation"
```

---

### Task 6: Final Verification And Release Build

**Files:**
- None (verification only).

- [ ] **Step 1: Run the full test suite**

Run (PowerShell, with workspace JDK 17):

```powershell
mvn clean test
```

Expected: `Tests run: 61, Failures: 0, Errors: 0, Skipped: 0` and `BUILD SUCCESS`.

- [ ] **Step 2: Run the release build**

Run:

```powershell
mvn clean package
```

Expected: `BUILD SUCCESS` and `target/yantu.war` is produced.

- [ ] **Step 3: Confirm the WAR exists**

Run:

```bash
ls -lh target/yantu.war
```

Expected: the file exists with non-zero size.

- [ ] **Step 4: Static authorization audit**

Confirm in code (not by running the server):

- `AdminFilter` (`src/main/java/com/yantu/filter/AdminFilter.java`) throws `ForbiddenException` for non-`ADMIN` users on `/admin/*` and `/api/admin/*`. Already true; no change.
- Both admin status APIs read the actor id from `WebUtil.requireLoginUser(request).getId()`, never from the request body. Already true from Task 4.
- `AdminServiceImpl.updateUserStatus` rejects `adminId.equals(userId)`. Already true from Task 1.

- [ ] **Step 5: Update `AGENTS.md` progress**

Edit `E:\jsp\AGENTS.md`. In the "执行原则" section, update the line that says Task 11 is next to reflect that Task 11 and Task 12 are complete and the next step is Task 13. Add a "当前已完成 Task 11" and "当前已完成 Task 12" section summarizing the new files and routes, following the style of the existing Task 5–10 sections.

- [ ] **Step 6: Commit**

```powershell
git add AGENTS.md
git commit -m "docs: mark admin and frontend completion tasks done"
```

---

## Self-Review

**1. Spec coverage:**

- Admin user list + status API → Task 1 (service/DAO) + Task 3 (page) + Task 4 (API). Covered.
- Admin resource review list + status API → Task 2 (service/DAO) + Task 3 (page) + Task 4 (API). Covered.
- Admin dashboard quick-entry → Task 3 Step 4. Covered.
- `/admin/*` and `/api/admin/*` 403 for students → existing `AdminFilter`, audited in Task 6 Step 4. Covered.
- Admin cannot disable own account → Task 1 Step 5 + tested Step 2. Covered.
- Resource rejection requires reason → Task 2 Step 5 + tested. Covered.
- Resource transitions `PENDING→APPROVED/REJECTED`, `APPROVED→OFFLINE` → Task 2 Step 5 + tested. Covered.
- `review_user_id` and `review_time` recorded → Task 2 Step 7 SQL + tested. Covered.
- Local vendor / no CDN → ECharts already local; no Bootstrap introduced (per decision). Covered.
- Completed sidebar navigation → Task 5 Step 2. Covered.
- CSRF on all POST → Task 5 Step 3 audit. Covered.
- `<c:out>` on user content → Task 5 Step 3 audit; admin JSPs use `<c:out>`. Covered.
- `mvn clean test` and `mvn clean package` → Task 6. Covered.

**2. Placeholder scan:** No TBD/TODO/placeholder text. All code steps contain full code.

**3. Type consistency:**

- `AdminService.listUsers(int,int,String,String)` → `PageResult<User>`: matches Task 1 interface, test, servlet.
- `AdminService.updateUserStatus(Long,Long,String)`: matches across Task 1 test, impl, Task 4 servlet.
- `AdminService.listResources(int,int,String)` → `PageResult<ResourceFile>`: matches Task 2 interface, test, servlet.
- `AdminService.reviewResource(Long,Long,String,String)`: matches Task 2 test, impl, Task 4 servlet.
- `UserDao.findAdminPage` / `updateStatus`: signatures match between Task 1 Step 1, Step 7 impl, and the fake DAO in the test.
- `ResourceFileDao.findAdminPage` / `updateReviewStatus`: signatures match between Task 2 Step 1, Step 7 impl, and the fake DAO in the test.
- `AdminServiceImpl` constructor `(UserDao, ResourceFileDao, Supplier<LocalDateTime>)` used consistently in Task 1 and Task 2 tests.

---

## Execution Handoff

Plan complete and saved to `docs/superpowers/plans/2026-06-26-admin-frontend-completion.md`. Two execution options:

**1. Subagent-Driven (recommended)** - I dispatch a fresh subagent per task, review between tasks, fast iteration.

**2. Inline Execution** - Execute tasks in this session using executing-plans, batch execution with checkpoints.

Which approach?
