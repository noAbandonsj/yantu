# Task 11-12 Admin and Frontend Completion Design

Date: 2026-06-25

## Scope

Implement Task 11 and Task 12 from `docs/superpowers/plans/2026-06-25-yantu-assistant-development.md`.

Included:

- Task 11 Admin Module
  - Admin user list and status update.
  - Admin resource review list and status update.
  - Simple admin dashboard with quick-entry cards.
- Task 12 Frontend Completion And Navigation
  - Complete custom component styles in `common.css` for existing class names.
  - Completed sidebar navigation.
  - Consistent CSRF handling, safe JSP output, and submit behavior checks.

Bootstrap decision: the codebase does not actually use Bootstrap. Pages use a
custom `common.css` with Bootstrap-like class names (`btn`, `btn-primary`,
`alert-success`, etc.) that are not defined, so they render unstyled. Rather
than introduce Bootstrap (which risks CSS conflicts and adds large vendor
files), Task 12 completes the custom component styles in `common.css` so the
existing class names render properly. No Bootstrap vendor files are added.

Excluded for this spec:

- Task 13 seed data, README completion, final release documentation.
- Admin dashboard statistics or charts.
- New frameworks or front-end architecture changes.

## Source Of Truth

The implementation follows the existing project documents:

- `AGENTS.md`
- `docs/superpowers/plans/2026-06-25-yantu-assistant-development.md`
- `docs/研途助手_开发说明.md`
- `docs/项目交接文档.md`

Existing constraints remain unchanged:

- JDK 17, Maven WAR, Tomcat 10.1, Jakarta Servlet 6.0.
- JSP + Servlet + JDBC.
- MySQL 8.x, HikariCP, Gson, BCrypt, Bootstrap 5, ECharts.
- Do not migrate to Spring Boot.
- Do not introduce Vue, React, or front-end separation.

## Architecture

The admin module uses the same layered style as the rest of the application:

```text
JSP page / Fetch API
  -> Servlet
  -> AdminService
  -> UserDao / ResourceFileDao
  -> JDBC / MySQL
```

Authorization remains centralized in the existing `AdminFilter`, which protects:

- `/admin/*`
- `/api/admin/*`

The service layer owns business rules. Servlets only parse requests, call services, and render JSP or JSON responses. DAO classes own SQL. JSP files do not access JDBC or implement business decisions.

## Admin Routes

Page routes:

| Method | Path | Purpose |
|---|---|---|
| GET | `/admin/dashboard` | Simple admin quick-entry page |
| GET | `/admin/users` | User list with pagination, keyword, and status filters |
| GET | `/admin/resources` | Resource review list with status filter |

JSON APIs:

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/admin/users/status` | Change a user's status |
| POST | `/api/admin/resources/status` | Approve, reject, or take a resource offline |

## Admin User Management

`GET /admin/users` supports these request parameters:

- `page`
- `size`
- `keyword`
- `status`

Rules:

- `keyword` matches username, nickname, or email.
- `status` may be empty, `ACTIVE`, or `DISABLED`.
- Results are returned through the existing `PageResult` pattern.
- User-originated values rendered in JSP must use `<c:out>`.

`POST /api/admin/users/status` accepts JSON:

```json
{
  "id": 123,
  "status": "DISABLED"
}
```

Rules:

- Only `ACTIVE` and `DISABLED` are accepted.
- The current admin ID comes from `LOGIN_USER`; client-provided identity is ignored.
- An admin cannot disable their own account.
- Missing or nonexistent users return a business error through the standard `ApiResponse` error path.
- Successful updates return standard `ApiResponse.ok(...)`.

## Admin Resource Review

`GET /admin/resources` supports these request parameters:

- `page`
- `size`
- `status`

Valid status filters:

- empty for all
- `PENDING`
- `APPROVED`
- `REJECTED`
- `OFFLINE`

`POST /api/admin/resources/status` accepts JSON:

```json
{
  "id": 123,
  "status": "REJECTED",
  "rejectReason": "资料不清晰"
}
```

Rules:

- Accepted target statuses: `APPROVED`, `REJECTED`, `OFFLINE`.
- Allowed transitions:
  - `PENDING -> APPROVED`
  - `PENDING -> REJECTED`
  - `APPROVED -> OFFLINE`
- Rejecting a resource requires `rejectReason`.
- The service records `review_user_id` from the current admin and `review_time` from the server clock.
- Taking a resource offline does not delete the physical file.
- Client-provided reviewer identity is ignored.

## Admin Dashboard

`/admin/dashboard` is intentionally simple. It displays quick-entry cards for:

- User management.
- Resource review.
- Return to normal user-facing pages.

It does not query extra statistics in this task.

## Files To Add

Backend:

```text
src/main/java/com/yantu/service/AdminService.java
src/main/java/com/yantu/service/impl/AdminServiceImpl.java
src/main/java/com/yantu/servlet/admin/AdminDashboardServlet.java
src/main/java/com/yantu/servlet/admin/AdminUsersServlet.java
src/main/java/com/yantu/servlet/admin/AdminUserStatusServlet.java
src/main/java/com/yantu/servlet/admin/AdminResourcesServlet.java
src/main/java/com/yantu/servlet/admin/AdminResourceStatusServlet.java
```

Frontend:

```text
src/main/webapp/WEB-INF/views/admin/dashboard.jsp
src/main/webapp/WEB-INF/views/admin/users.jsp
src/main/webapp/WEB-INF/views/admin/resources.jsp
src/main/webapp/static/js/admin.js
```

Vendor assets:

```text
src/main/webapp/static/vendor/echarts/echarts.min.js
```

ECharts already exists locally. No Bootstrap vendor files are added; component
styles live in `common.css`.

## Files To Modify

Expected modifications include:

```text
src/main/java/com/yantu/dao/UserDao.java
src/main/java/com/yantu/dao/impl/UserDaoImpl.java
src/main/java/com/yantu/dao/ResourceFileDao.java
src/main/java/com/yantu/dao/impl/ResourceFileDaoImpl.java
src/main/webapp/WEB-INF/views/common/sidebar.jspf
src/main/webapp/WEB-INF/views/common/header.jspf
src/main/webapp/WEB-INF/views/common/footer.jspf
src/main/webapp/static/css/common.css
src/main/webapp/static/js/common.js
```

DAO modifications should be limited to admin queries and status updates needed by `AdminService`.

## Frontend Completion

Task 12 implementation keeps the existing visual style and completes delivery requirements:

- Pages must not rely on any CDN. ECharts is already local; no Bootstrap CDN exists.
- `common.css` must define the component class names already used in JSPs:
  `btn`, `btn-primary`, `btn-danger`, `btn-sm`, `alert`, `alert-success`,
  `alert-danger`, `form-control`, `table`, `card`, and `empty-state` if missing.
- Sidebar links include:
  - Dashboard
  - Learning plans
  - Pomodoro timer
  - Daily checkin
  - Wrong questions
  - Resource center
  - My uploads
  - Statistics
  - Admin pages only when `LOGIN_USER.role == 'ADMIN'`
- Modified forms and Fetch POST calls include CSRF.
- Submit buttons should be disabled while submitting where the current shared scripts support it.
- User-originated content is rendered with `<c:out>`.

## Error Handling

Existing filters and exception handling remain the standard:

- Page requests forward to error JSPs.
- API requests return JSON `ApiResponse` errors.
- Business validation failures use existing exception types where appropriate.
- System exceptions continue through `ExceptionHandlingFilter`.

## Testing And Verification

Implementation should add or update unit tests for service-level admin rules where practical, especially:

- Admin cannot disable their own account.
- Invalid user status is rejected.
- Resource rejection requires a reason.
- Invalid resource transitions are rejected.
- Valid resource review records reviewer and review time.

Required final commands:

```bash
mvn clean test
mvn clean package
```

Expected final evidence:

- Tests pass with zero failures and zero errors.
- `target/yantu.war` is generated.

Manual/code-level checks:

- Student access to `/admin/*` and `/api/admin/*` returns 403 through `AdminFilter`.
- Admin access to `/admin/users` and `/admin/resources` succeeds.
- POST admin APIs require CSRF.
- Admin cannot disable their own account.
- Pending resources can be approved or rejected; approved resources can be taken offline.
- JSP files under `WEB-INF/views` remain inaccessible directly.
- No page depends on any CDN; existing `btn`/`alert`/`form-control` class names render via `common.css`.
