# Yantu Assistant Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build the first deployable version of the Yantu Assistant JSP + Servlet + JDBC learning-management application described in `E:\jsp\docs\研途助手_开发说明.md`.

**Architecture:** The application is a Maven WAR deployed to Tomcat 10.1. Requests flow through ordered filters, then `@WebServlet` controllers, then service classes, DAO classes, HikariCP, and MySQL. JSP files under `WEB-INF/views` render pages, while `/api/*` endpoints return Gson JSON responses.

**Tech Stack:** JDK 17, Maven, Tomcat 10.1, Jakarta Servlet 6.0, JSP/JSTL, JDBC, HikariCP 5.1.0, MySQL Connector/J 8.4.0, Gson 2.11.0, BCrypt, SLF4J/Logback, Bootstrap 5, Fetch API, ECharts.

---

## Scope Strategy

The Markdown spec covers several independent subsystems. Execute this plan in stages so each stage produces software that can be compiled and manually checked before the next stage begins.

Stage order:

1. Foundation: Maven project, database schema, configuration, connection pool, utilities, filters, error pages, shared layout.
2. Identity: registration, login, logout, profile, password update, session handling, CSRF.
3. Learning plan: plan list, create, edit, delete, status switch, progress calculation.
4. Study flow: dashboard, checkin, manual study record, pomodoro start/running/complete/cancel.
5. Content: wrong-question CRUD with images, resource upload/download/review flow.
6. Reporting and admin: statistics APIs, ECharts pages, user admin, resource admin.
7. Integration: full acceptance run, README, seed data, WAR packaging.

Do not start a later stage until the current stage builds and its listed checks pass.

---

## File Map

Create or modify these paths under `E:\jsp`.

Core project files:

- `pom.xml`: WAR packaging and locked dependency versions.
- `README.md`: local setup, database initialization, Tomcat deployment, admin bootstrap.
- `.gitignore`: ignores build output, IDE files, local config, upload files.

Backend foundation:

- `src/main/resources/application-example.properties`: example configuration.
- `src/main/resources/db/schema.sql`: MySQL DDL from the Markdown spec.
- `src/main/resources/db/index.sql`: extra indexes only when schema needs separate index changes.
- `src/main/resources/logback.xml`: console logging with no sensitive data.
- `src/main/java/com/yantu/config/AppConfig.java`: loads `-Dyantu.config` or classpath properties.
- `src/main/java/com/yantu/listener/ApplicationContextListener.java`: initializes config, HikariCP, upload directories, optional initial admin.
- `src/main/java/com/yantu/util/DbUtil.java`: exposes the shared `DataSource` and transaction helpers.
- `src/main/java/com/yantu/util/JsonUtil.java`: Gson serialization helpers.
- `src/main/java/com/yantu/util/PasswordUtil.java`: BCrypt cost 12 hash and verify.
- `src/main/java/com/yantu/util/ValidationUtil.java`: shared input validation.
- `src/main/java/com/yantu/util/WebUtil.java`: request parsing, session user lookup, redirects, JSON output.
- `src/main/java/com/yantu/util/FileUtil.java`: upload filename, extension, path-normalization helpers.
- `src/main/java/com/yantu/util/DateTimeUtil.java`: `Asia/Shanghai` date and time helpers.

Shared DTOs and exceptions:

- `src/main/java/com/yantu/dto/ApiResponse.java`
- `src/main/java/com/yantu/dto/PageResult.java`
- `src/main/java/com/yantu/dto/LoginUserDTO.java`
- `src/main/java/com/yantu/exception/BusinessException.java`
- `src/main/java/com/yantu/exception/ValidationException.java`
- `src/main/java/com/yantu/exception/ForbiddenException.java`
- `src/main/java/com/yantu/exception/NotFoundException.java`

Filters and web config:

- `src/main/webapp/WEB-INF/web.xml`: filter order, session timeout, error pages.
- `src/main/java/com/yantu/filter/EncodingFilter.java`
- `src/main/java/com/yantu/filter/ExceptionHandlingFilter.java`
- `src/main/java/com/yantu/filter/AuthenticationFilter.java`
- `src/main/java/com/yantu/filter/AdminFilter.java`
- `src/main/java/com/yantu/filter/CsrfFilter.java`

Entities:

- `src/main/java/com/yantu/entity/User.java`
- `src/main/java/com/yantu/entity/StudyPlan.java`
- `src/main/java/com/yantu/entity/StudyRecord.java`
- `src/main/java/com/yantu/entity/Checkin.java`
- `src/main/java/com/yantu/entity/WrongQuestion.java`
- `src/main/java/com/yantu/entity/ResourceFile.java`

Feature packages:

- Auth/user: `dao/UserDao.java`, `dao/impl/UserDaoImpl.java`, `service/AuthService.java`, `service/UserService.java`, `service/impl/AuthServiceImpl.java`, `service/impl/UserServiceImpl.java`, `servlet/auth/*`, `servlet/user/*`.
- Plans: `dao/StudyPlanDao.java`, `dao/impl/StudyPlanDaoImpl.java`, `service/StudyPlanService.java`, `service/impl/StudyPlanServiceImpl.java`, `servlet/plan/*`.
- Study/checkin/timer: `dao/StudyRecordDao.java`, `dao/CheckinDao.java`, `dao/impl/StudyRecordDaoImpl.java`, `dao/impl/CheckinDaoImpl.java`, `service/StudyTimerService.java`, `service/CheckinService.java`, `service/impl/*`, `servlet/study/*`.
- Wrong questions: `dao/WrongQuestionDao.java`, `dao/impl/WrongQuestionDaoImpl.java`, `service/WrongQuestionService.java`, `service/impl/WrongQuestionServiceImpl.java`, `servlet/wrong/*`.
- Resources: `dao/ResourceFileDao.java`, `dao/impl/ResourceFileDaoImpl.java`, `service/ResourceService.java`, `service/impl/ResourceServiceImpl.java`, `servlet/resource/*`.
- Statistics/admin: `dao/StatisticsDao.java`, `dao/impl/StatisticsDaoImpl.java`, `service/StatisticsService.java`, `service/AdminService.java`, `service/impl/*`, `servlet/stats/*`, `servlet/admin/*`.

Frontend:

- `src/main/webapp/index.jsp`: redirects to `/dashboard` or `/auth/login`.
- `src/main/webapp/WEB-INF/views/common/header.jspf`
- `src/main/webapp/WEB-INF/views/common/sidebar.jspf`
- `src/main/webapp/WEB-INF/views/common/footer.jspf`
- `src/main/webapp/WEB-INF/views/common/pagination.jspf`
- `src/main/webapp/WEB-INF/views/auth/login.jsp`
- `src/main/webapp/WEB-INF/views/auth/register.jsp`
- `src/main/webapp/WEB-INF/views/user/profile.jsp`
- `src/main/webapp/WEB-INF/views/plan/list.jsp`
- `src/main/webapp/WEB-INF/views/plan/form.jsp`
- `src/main/webapp/WEB-INF/views/study/dashboard.jsp`
- `src/main/webapp/WEB-INF/views/study/timer.jsp`
- `src/main/webapp/WEB-INF/views/study/checkin.jsp`
- `src/main/webapp/WEB-INF/views/wrong/list.jsp`
- `src/main/webapp/WEB-INF/views/wrong/form.jsp`
- `src/main/webapp/WEB-INF/views/resource/list.jsp`
- `src/main/webapp/WEB-INF/views/resource/mine.jsp`
- `src/main/webapp/WEB-INF/views/resource/upload.jsp`
- `src/main/webapp/WEB-INF/views/stats/index.jsp`
- `src/main/webapp/WEB-INF/views/admin/dashboard.jsp`
- `src/main/webapp/WEB-INF/views/admin/users.jsp`
- `src/main/webapp/WEB-INF/views/admin/resources.jsp`
- `src/main/webapp/WEB-INF/views/error/403.jsp`
- `src/main/webapp/WEB-INF/views/error/404.jsp`
- `src/main/webapp/WEB-INF/views/error/500.jsp`
- `src/main/webapp/static/css/common.css`
- `src/main/webapp/static/js/common.js`
- `src/main/webapp/static/js/api.js`
- `src/main/webapp/static/js/timer.js`
- `src/main/webapp/static/js/stats.js`
- `src/main/webapp/static/js/admin.js`

Tests:

- `src/test/java/com/yantu/util/PasswordUtilTest.java`
- `src/test/java/com/yantu/util/ValidationUtilTest.java`
- `src/test/java/com/yantu/service/StudyPlanServiceTest.java`
- `src/test/java/com/yantu/service/StudyTimerServiceTest.java`
- `src/test/java/com/yantu/service/StatisticsServiceTest.java`
- `src/test/java/com/yantu/service/CsrfFilterTest.java`

---

### Task 1: Maven Project Skeleton

**Files:**
- Create: `E:\jsp\pom.xml`
- Create: `E:\jsp\.gitignore`
- Create: `E:\jsp\README.md`
- Create directories listed in the File Map.

- [ ] **Step 1: Create the Maven WAR project structure**

Create the package and webapp directories exactly as listed in the File Map.

- [ ] **Step 2: Add `pom.xml` with locked dependencies**

Use the versions from `E:\jsp\docs\研途助手_开发说明.md`: Servlet 6.0.0, JSTL 3.0.1, HikariCP 5.1.0, MySQL Connector/J 8.4.0, Gson 2.11.0, jBCrypt 0.4, SLF4J 2.0.13, Logback 1.5.6, JUnit Jupiter 5.10.2.

- [ ] **Step 3: Add empty webapp entrypoint and minimal README**

`index.jsp` must redirect to `${pageContext.request.contextPath}/dashboard`.

- [ ] **Step 4: Verify Maven recognizes the project**

Run:

```powershell
mvn -q -DskipTests package
```

Expected: build reaches WAR packaging. If it fails because no Java sources exist, fix only project structure or plugin configuration.

- [ ] **Step 5: Commit**

```powershell
git add pom.xml .gitignore README.md src
git commit -m "chore: create yantu maven web skeleton"
```

---

### Task 2: Database Schema And Configuration

**Files:**
- Create: `E:\jsp\src\main\resources\application-example.properties`
- Create: `E:\jsp\src\main\resources\db\schema.sql`
- Create: `E:\jsp\src\main\resources\logback.xml`
- Create: `E:\jsp\src\main\java\com\yantu\config\AppConfig.java`
- Create: `E:\jsp\src\main\java\com\yantu\listener\ApplicationContextListener.java`
- Create: `E:\jsp\src\main\java\com\yantu\util\DbUtil.java`

- [ ] **Step 1: Copy the DDL from the Markdown spec**

`schema.sql` must create `yantu_assistant` and these tables: `app_user`, `study_plan`, `study_record`, `checkin`, `wrong_question`, `resource_file`.

- [ ] **Step 2: Add example properties**

Use these keys exactly: `db.url`, `db.username`, `db.password`, `db.pool.maximumPoolSize`, `upload.root`, `upload.resource.maxBytes`, `upload.image.maxBytes`, `app.timezone`.

- [ ] **Step 3: Implement configuration loading**

`AppConfig` reads `System.getProperty("yantu.config")` first. If absent, it reads `application.properties` from the classpath.

- [ ] **Step 4: Implement application startup checks**

`ApplicationContextListener` initializes HikariCP, validates one database connection, creates or checks `upload.root`, and stores the data source through `DbUtil`.

- [ ] **Step 5: Verify compilation**

Run:

```powershell
mvn test
```

Expected: compilation succeeds. No live database integration is required in this step.

- [ ] **Step 6: Commit**

```powershell
git add src/main/resources src/main/java/com/yantu/config src/main/java/com/yantu/listener src/main/java/com/yantu/util/DbUtil.java
git commit -m "chore: add database schema and application config"
```

---

### Task 3: Shared DTOs, Utilities, And Exceptions

**Files:**
- Create DTO, exception, and util files listed in the File Map.
- Create tests: `PasswordUtilTest.java`, `ValidationUtilTest.java`.

- [ ] **Step 1: Add DTO classes**

`ApiResponse<T>` contains `success`, `code`, `message`, `data`. `PageResult<T>` contains `items`, `page`, `size`, `total`, `totalPages`. `LoginUserDTO` contains `id`, `username`, `nickname`, `role`.

- [ ] **Step 2: Add exception classes**

Each exception stores a message. `BusinessException` also stores a string `code` and default HTTP conflict semantics for duplicate checkin and running timer conflicts.

- [ ] **Step 3: Add `PasswordUtil`**

Hash with BCrypt cost 12 and verify with `BCrypt.checkpw`.

- [ ] **Step 4: Add `JsonUtil` and `WebUtil`**

JSON responses must always match `ApiResponse`. `WebUtil` must parse long parameters safely and reject invalid IDs with `ValidationException`.

- [ ] **Step 5: Add `ValidationUtil` tests**

Cover username, password, email, plan minutes, timer minutes, manual-record minutes, and required string length.

- [ ] **Step 6: Verify tests**

Run:

```powershell
mvn test
```

Expected: utility tests pass.

- [ ] **Step 7: Commit**

```powershell
git add src/main/java/com/yantu/dto src/main/java/com/yantu/exception src/main/java/com/yantu/util src/test/java/com/yantu/util
git commit -m "chore: add shared dto utilities and exceptions"
```

---

### Task 4: Filters, CSRF, Error Handling, And Layout Shell

**Files:**
- Create: `E:\jsp\src\main\webapp\WEB-INF\web.xml`
- Create filter classes listed in the File Map.
- Create common JSP fragments and error pages.
- Create: `E:\jsp\src\main\webapp\static\css\common.css`
- Create: `E:\jsp\src\main\webapp\static\js\common.js`
- Create: `E:\jsp\src\main\webapp\static\js\api.js`

- [ ] **Step 1: Register filters in `web.xml`**

Order must be: `EncodingFilter`, `ExceptionHandlingFilter`, `AuthenticationFilter`, `AdminFilter`, `CsrfFilter`.

- [ ] **Step 2: Implement public route allowlist**

Allow `/auth/login`, `/auth/register`, `/static/*`, and `/WEB-INF/views/error/*`. Protect `/dashboard`, `/plans/*`, `/study/*`, `/checkin/*`, `/wrong-questions/*`, `/resources/*`, `/stats/*`, `/api/*`, and `/user/*`.

- [ ] **Step 3: Implement CSRF enforcement**

GET requests pass. POST, PUT, PATCH, and DELETE require form `_csrf` or header `X-CSRF-Token`. Missing or mismatched tokens return 403.

- [ ] **Step 4: Implement API/page error split**

Requests whose path starts with `/api/` return JSON errors. Page requests forward to `403.jsp`, `404.jsp`, or `500.jsp`.

- [ ] **Step 5: Add shared JSP shell**

All page JSPs must set `ctx`, expose `window.APP_CONTEXT`, expose `window.CSRF_TOKEN`, and include common CSS/JS.

- [ ] **Step 6: Verify build**

Run:

```powershell
mvn test
```

Expected: compilation succeeds and CSRF/filter utility tests pass.

- [ ] **Step 7: Commit**

```powershell
git add src/main/java/com/yantu/filter src/main/webapp/WEB-INF src/main/webapp/static
git commit -m "feat: add filters error handling and shared layout"
```

---

### Task 5: User Identity Module

**Files:**
- Create: `User.java`, `UserDao.java`, `UserDaoImpl.java`, `AuthService.java`, `UserService.java`, `AuthServiceImpl.java`, `UserServiceImpl.java`.
- Create servlets under `E:\jsp\src\main\java\com\yantu\servlet\auth` and `E:\jsp\src\main\java\com\yantu\servlet\user`.
- Create JSPs: `auth/login.jsp`, `auth/register.jsp`, `user/profile.jsp`.

- [ ] **Step 1: Implement DAO methods**

Methods required: find by username, find by id, insert student, update last login time, update profile, update password hash, check email uniqueness.

- [ ] **Step 2: Implement registration rules**

Username 4-30 chars with letters, numbers, underscore. Password 8-30 chars with at least one letter and one number. Role is always `STUDENT`; status is always `ACTIVE`.

- [ ] **Step 3: Implement login rules**

Return the same message for missing username and wrong password: `用户名或密码错误`. Reject `DISABLED` users. On success call `request.changeSessionId()` and store `LOGIN_USER`.

- [ ] **Step 4: Implement logout, profile, and password update**

Logout invalidates the session. Profile updates nickname and email. Password update verifies old password and matching confirmation.

- [ ] **Step 5: Verify manual routes**

Deploy locally and check: register, login, logout, profile update, password update, disabled-user login rejection.

- [ ] **Step 6: Commit**

```powershell
git add src/main/java/com/yantu/entity/User.java src/main/java/com/yantu/dao src/main/java/com/yantu/service src/main/java/com/yantu/servlet/auth src/main/java/com/yantu/servlet/user src/main/webapp/WEB-INF/views/auth src/main/webapp/WEB-INF/views/user
git commit -m "feat(auth): add registration login and profile flows"
```

---

### Task 6: Learning Plan Module

**Files:**
- Create: `StudyPlan.java`, `StudyPlanDao.java`, `StudyPlanDaoImpl.java`, `StudyPlanService.java`, `StudyPlanServiceImpl.java`.
- Create servlets under `E:\jsp\src\main\java\com\yantu\servlet\plan`.
- Create JSPs: `plan/list.jsp`, `plan/form.jsp`.
- Create test: `StudyPlanServiceTest.java`.

- [ ] **Step 1: Add service tests for plan validation and ownership**

Cover invalid date range, invalid daily minutes, edit by non-owner, delete by non-owner, and completed plan progress cap at 100.

- [ ] **Step 2: Implement DAO ownership queries**

Every read/update/delete by ID must include both `id` and `user_id`.

- [ ] **Step 3: Implement CRUD and status switch**

Support list filters `page`, `size`, `status`, `subject`; create/edit/delete/status POST routes; PRG after successful form submissions.

- [ ] **Step 4: Implement plan progress calculation**

Use the formula in Markdown section 6.2. Count only `study_record.status='COMPLETED'`.

- [ ] **Step 5: Verify**

Run:

```powershell
mvn test
```

Manual check: a student cannot edit another student's plan by changing form ID.

- [ ] **Step 6: Commit**

```powershell
git add src/main/java/com/yantu/entity/StudyPlan.java src/main/java/com/yantu/dao src/main/java/com/yantu/service src/main/java/com/yantu/servlet/plan src/main/webapp/WEB-INF/views/plan src/test/java/com/yantu/service/StudyPlanServiceTest.java
git commit -m "feat(plan): add learning plan management"
```

---

### Task 7: Dashboard, Checkin, Manual Record, And Pomodoro

**Files:**
- Create: `StudyRecord.java`, `Checkin.java`, study/checkin DAO and service classes.
- Create servlets under `E:\jsp\src\main\java\com\yantu\servlet\study`.
- Create JSPs: `study/dashboard.jsp`, `study/timer.jsp`, `study/checkin.jsp`.
- Create JS: `static/js/timer.js`.
- Create test: `StudyTimerServiceTest.java`.

- [ ] **Step 1: Add timer service tests**

Cover one running record per user, repeated start returns conflict, complete before allowed time fails, cancel does not add duration, stale running record older than 24 hours is cancelled.

- [ ] **Step 2: Implement checkin**

`POST /api/checkin` uses server date, permits checkin without study records, and relies on `uk_checkin_user_date` to prevent duplicates.

- [ ] **Step 3: Implement manual study record**

`POST /study-record/manual` accepts optional `planId`, subject, study date, duration minutes, and note. Duration must be 1-720 minutes; date cannot be after today.

- [ ] **Step 4: Implement pomodoro start**

Use a transaction. Lock current user with `SELECT id FROM app_user WHERE id=? FOR UPDATE`, then check running record, then insert `RUNNING`.

- [ ] **Step 5: Implement running, complete, and cancel APIs**

`GET /api/study-record/running` returns `data=null` when no timer is running. Complete sets `duration_minutes=planned_minutes`. Cancel sets status `CANCELLED` with zero effective duration.

- [ ] **Step 6: Implement server-time based frontend timer**

`timer.js` computes remaining seconds from `startTime`, `serverTime`, and local elapsed time. It does not use simple per-second decrement as the source of truth.

- [ ] **Step 7: Verify**

Run:

```powershell
mvn test
```

Manual check: start timer, refresh page, same running timer appears; second start returns 409; cancel does not appear in statistics.

- [ ] **Step 8: Commit**

```powershell
git add src/main/java/com/yantu/entity/StudyRecord.java src/main/java/com/yantu/entity/Checkin.java src/main/java/com/yantu/dao src/main/java/com/yantu/service src/main/java/com/yantu/servlet/study src/main/webapp/WEB-INF/views/study src/main/webapp/static/js/timer.js src/test/java/com/yantu/service/StudyTimerServiceTest.java
git commit -m "feat(study): add checkin manual records and pomodoro"
```

---

### Task 8: Wrong Question Module

**Files:**
- Create: `WrongQuestion.java`, `WrongQuestionDao.java`, `WrongQuestionDaoImpl.java`, `WrongQuestionService.java`, `WrongQuestionServiceImpl.java`.
- Create servlets under `E:\jsp\src\main\java\com\yantu\servlet\wrong`.
- Create JSPs: `wrong/list.jsp`, `wrong/form.jsp`.

- [ ] **Step 1: Implement upload validation**

Allow `jpg`, `jpeg`, `png`, `webp`; maximum size is `upload.image.maxBytes`. Require `question_text` or image.

- [ ] **Step 2: Implement CRUD with owner checks**

List supports `page`, `size`, `subject`, `masteryStatus`, `keyword`. Edit, delete, and mastery update use `id + user_id`.

- [ ] **Step 3: Implement file cleanup**

When replacing an image, delete the old image after the new database update succeeds. If database update fails after saving a new temp file, delete the new temp file.

- [ ] **Step 4: Verify**

Manual check: text-only question saves; image-only question saves; empty question fails; invalid extension fails; deleting a question removes its image file.

- [ ] **Step 5: Commit**

```powershell
git add src/main/java/com/yantu/entity/WrongQuestion.java src/main/java/com/yantu/dao src/main/java/com/yantu/service src/main/java/com/yantu/servlet/wrong src/main/webapp/WEB-INF/views/wrong
git commit -m "feat(wrong): add wrong question management"
```

---

### Task 9: Resource Center Module

**Files:**
- Create: `ResourceFile.java`, `ResourceFileDao.java`, `ResourceFileDaoImpl.java`, `ResourceService.java`, `ResourceServiceImpl.java`.
- Create servlets under `E:\jsp\src\main\java\com\yantu\servlet\resource`.
- Create JSPs: `resource/list.jsp`, `resource/mine.jsp`, `resource/upload.jsp`.

- [ ] **Step 1: Implement upload validation**

Allow `pdf`, `doc`, `docx`, `ppt`, `pptx`, `xls`, `xlsx`, `zip`; maximum size is `upload.resource.maxBytes`.

- [ ] **Step 2: Implement atomic file save and database insert**

Save to temp file, insert metadata in a transaction, move temp file to final path, commit transaction, and delete temp/final file on failure according to the Markdown file-storage flow.

- [ ] **Step 3: Implement lists and delete**

`/resources` returns only `APPROVED`. `/resources/mine` returns the current user's uploads. Uploaders can delete only their own `PENDING` or `REJECTED` resources.

- [ ] **Step 4: Implement download**

Normalize the final filesystem path and confirm it remains under `upload.root`. Students download only `APPROVED`; admins can download all states. Increment `download_count` atomically.

- [ ] **Step 5: Verify**

Manual check: pending resource is visible in mine, hidden from public list, downloadable by admin, not downloadable by ordinary student until approved.

- [ ] **Step 6: Commit**

```powershell
git add src/main/java/com/yantu/entity/ResourceFile.java src/main/java/com/yantu/dao src/main/java/com/yantu/service src/main/java/com/yantu/servlet/resource src/main/webapp/WEB-INF/views/resource
git commit -m "feat(resource): add upload download and resource center"
```

---

### Task 10: Statistics Module

**Files:**
- Create: `StatisticsDao.java`, `StatisticsDaoImpl.java`, `StatisticsService.java`, `StatisticsServiceImpl.java`.
- Create servlets under `E:\jsp\src\main\java\com\yantu\servlet\stats`.
- Create JSP: `stats/index.jsp`.
- Create JS: `static/js/stats.js`.
- Create test: `StatisticsServiceTest.java`.

- [ ] **Step 1: Add statistics service tests**

Cover daily data date filling, today's minutes, week/month minutes, subject grouping, continuous checkin count, and plan completion formula.

- [ ] **Step 2: Implement DAO SQL**

All statistics filter by current `user_id` and `study_record.status='COMPLETED'`.

- [ ] **Step 3: Implement APIs**

Add `/api/stats/overview`, `/api/stats/daily?days=7`, `/api/stats/subjects?range=month`, `/api/stats/checkins?days=30`, `/api/stats/plans`.

- [ ] **Step 4: Implement ECharts page**

Render minutes from the API and format display as `X 小时 Y 分钟` in JavaScript.

- [ ] **Step 5: Verify**

Run:

```powershell
mvn test
```

Manual check: a date with no study record appears with 0 minutes in the daily chart.

- [ ] **Step 6: Commit**

```powershell
git add src/main/java/com/yantu/dao src/main/java/com/yantu/service src/main/java/com/yantu/servlet/stats src/main/webapp/WEB-INF/views/stats src/main/webapp/static/js/stats.js src/test/java/com/yantu/service/StatisticsServiceTest.java
git commit -m "feat(stats): add learning statistics"
```

---

### Task 11: Admin Module

**Files:**
- Create: `AdminService.java`, `AdminServiceImpl.java`.
- Create servlets under `E:\jsp\src\main\java\com\yantu\servlet\admin`.
- Create JSPs: `admin/dashboard.jsp`, `admin/users.jsp`, `admin/resources.jsp`.
- Create JS: `static/js/admin.js`.

- [ ] **Step 1: Implement admin user list and status API**

`GET /admin/users` supports pagination, keyword, and status. `POST /api/admin/users/status` changes user status and rejects self-disable.

- [ ] **Step 2: Implement resource review API**

`GET /admin/resources` lists resources by status. `POST /api/admin/resources/status` supports `APPROVED`, `REJECTED`, and `OFFLINE`; rejection stores `reject_reason`.

- [ ] **Step 3: Verify admin authorization**

Student access to `/admin/users` and `/api/admin/users/status` returns 403. Admin access succeeds.

- [ ] **Step 4: Commit**

```powershell
git add src/main/java/com/yantu/service/AdminService.java src/main/java/com/yantu/service/impl/AdminServiceImpl.java src/main/java/com/yantu/servlet/admin src/main/webapp/WEB-INF/views/admin src/main/webapp/static/js/admin.js
git commit -m "feat(admin): add user and resource administration"
```

---

### Task 12: Frontend Completion And Navigation

**Files:**
- Modify all JSP files under `E:\jsp\src\main\webapp\WEB-INF\views`.
- Modify static CSS/JS files under `E:\jsp\src\main\webapp\static`.
- Add local vendor files under `E:\jsp\src\main\webapp\static\vendor`.

- [ ] **Step 1: Add local vendor assets**

Save Bootstrap 5 and ECharts locally under `static/vendor`; pages must not rely on CDN.

- [ ] **Step 2: Complete navigation**

Sidebar must link to dashboard, plans, timer, checkin, wrong questions, resources, my uploads, stats, and admin pages only when the role is `ADMIN`.

- [ ] **Step 3: Apply consistent form behavior**

All forms include `_csrf`. All POST buttons disable while submitting. All user-originated text uses `<c:out>`.

- [ ] **Step 4: Verify page smoke test**

Manual check every GET route in the Markdown page-route table returns a page for an authenticated user, and direct access to a JSP under `WEB-INF/views` is impossible.

- [ ] **Step 5: Commit**

```powershell
git add src/main/webapp
git commit -m "feat(ui): complete jsp layout and navigation"
```

---

### Task 13: Integration, Seed Data, README, And Release Build

**Files:**
- Modify: `E:\jsp\README.md`
- Create: `E:\jsp\src\main\resources\db\seed-dev.sql`
- Verify all source files.

- [ ] **Step 1: Add development seed data**

`seed-dev.sql` creates at least one admin, two students, several plans, completed study records across seven days, checkins, wrong questions, and resources in all statuses. Password hashes must be BCrypt hashes, not clear text.

- [ ] **Step 2: Complete README**

README must include JDK 17, Maven, Tomcat 10.1, MySQL setup, schema execution, upload-root creation, external config path, admin env vars, build commands, and default URL.

- [ ] **Step 3: Run full verification**

Run:

```powershell
mvn clean test
mvn clean package
```

Expected: tests pass and `target/yantu.war` is produced.

- [ ] **Step 4: Manual acceptance checklist**

Verify these exact outcomes:

- Register, login, logout, and password update work.
- Student cannot access admin page.
- Student cannot edit another student's plan.
- Plan CRUD works.
- Timer refresh restores the running timer.
- Repeated timer start returns 409.
- Cancelled timer is excluded from statistics.
- Daily checkin cannot repeat.
- Wrong-question and resource upload reject invalid type and oversize files.
- Ordinary student can download only approved resources.
- Statistics match database aggregate results.
- POST request without CSRF returns 403.

- [ ] **Step 5: Commit**

```powershell
git add README.md src/main/resources/db src
git commit -m "chore: finalize docs seed data and release build"
```

---

## Execution Recommendation

Start with Task 1 through Task 4 as the first development batch. That batch creates the project foundation, routing safety, shared DTOs, JSON shape, CSRF behavior, error handling, and JSP shell. After that baseline compiles, implement one feature module per batch in this order: auth, plans, study flow, wrong questions, resources, statistics, admin.

## Self-Review

Spec coverage:

- Frontend directory, page routes, JSP rules, CSRF, Ajax, timer frontend, and stats page are covered by Tasks 4, 7, 10, and 12.
- Backend architecture, Maven dependencies, config loading, schema, filters, exceptions, interfaces, file storage, initial admin, safety, logging, build, and acceptance are covered by Tasks 1 through 13.
- Data isolation is explicitly required in Tasks 5 through 11.
- Build and package verification are required in Tasks 1, 2, 3, 4, 6, 7, 10, and 13.

Red-flag scan:

- This plan contains no deferred requirement labels.
- Each task has concrete files, commands, and acceptance checks.

Type and naming consistency:

- The database user table is consistently named `app_user`.
- The session key is consistently named `LOGIN_USER`.
- The JSON response wrapper is consistently named `ApiResponse`.
- Timer statuses are consistently `RUNNING`, `COMPLETED`, and `CANCELLED`.
