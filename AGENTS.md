# AGENTS.md

本文件是 `E:\jsp` 项目的项目记忆。后续开发者或 AI Agent 开始任务前，先读本文件，再读 `docs/研途助手_开发说明.md` 和 `docs/项目交接文档.md`。

## 项目目标

研途助手是大学生考研学习管理平台，采用传统 Java Web 单体架构。

必须保持技术路线：

- JDK 17
- Maven WAR
- Tomcat 10.1
- Jakarta Servlet 6.0
- JSP + JSTL
- JDBC
- MySQL 8.x
- HikariCP
- Gson
- BCrypt
- Bootstrap 5
- 原生 JavaScript + Fetch API
- ECharts

不要改成 Spring Boot，不要做前后端分离，不要引入 Vue 或 React。

## 执行原则

- 开始执行任务前，先明确自己要做什么，明确后再动手。
- 优先按 `docs/superpowers/plans/2026-06-25-yantu-assistant-development.md` 的任务顺序开发。
- 当前第一批底座、Task 5 用户中心、Task 6 学习计划模块、Task 7 学习记录 / 打卡 / 番茄钟、Task 8 错题本、Task 9 资料中心、Task 10 学习统计、Task 11 管理后台、Task 12 前端收尾、Task 13 README / 测试数据 / 最终部署说明已全部完成，开发计划 13 个任务全部交付。
- 不要跳过用户中心直接做业务模块，因为后续本人数据隔离依赖 `LOGIN_USER.id`。
- 每完成一个阶段都要运行 Maven 验证。
- 当前目录已经是 Git 仓库，提交前必须先运行 Maven 验证。

## 当前已完成

已完成开发计划 Task 1 到 Task 4：

- Maven WAR 项目骨架
- `pom.xml`
- `.gitignore`
- README 初版
- `src/main/resources/db/schema.sql`
- `src/main/resources/application-example.properties`
- `src/main/resources/logback.xml`
- `AppConfig`
- `ApplicationContextListener`
- `DbUtil`
- DTO：`ApiResponse`、`PageResult`、`LoginUserDTO`
- 异常：`BusinessException`、`ValidationException`、`ForbiddenException`、`NotFoundException`
- 工具类：`PasswordUtil`、`ValidationUtil`、`JsonUtil`、`WebUtil`、`FileUtil`、`DateTimeUtil`
- Filter：`EncodingFilter`、`ExceptionHandlingFilter`、`AuthenticationFilter`、`AdminFilter`、`CsrfFilter`
- `WEB-INF/web.xml`
- 公共 JSP 片段：`header.jspf`、`sidebar.jspf`、`footer.jspf`、`pagination.jspf`
- 错误页：`403.jsp`、`404.jsp`、`500.jsp`
- 静态基础文件：`common.css`、`common.js`、`api.js`
- 测试：`AppConfigTest`、`PasswordUtilTest`、`ValidationUtilTest`、`CsrfFilterTest`

当前已经实现用户注册、登录、退出、个人资料、修改密码、Dashboard 真实统计、学习计划管理、每日打卡、手工学习记录、番茄钟、错题本、资料中心、学习统计详情、管理后台用户与资料审核，以及前端组件样式收尾、初始管理员环境变量引导、开发种子数据和完整 README。

开发计划 Task 1 到 Task 13 已全部完成。

## 当前已完成 Task 5

用户中心已完成并修复过一次代码审查发现的问题：

- `User` 实体
- `UserDao` / `UserDaoImpl`
- `AuthService` / `AuthServiceImpl`
- `UserService` / `UserServiceImpl`
- `LoginServlet`
- `RegisterServlet`
- `LogoutServlet`
- `ProfileServlet`
- `PasswordServlet`
- `DashboardServlet`
- `auth/login.jsp`
- `auth/register.jsp`
- `user/profile.jsp`
- `study/dashboard.jsp`
- 回归测试：`LoginServletTest`、`RegisterServletTest`、`PasswordServletTest`
- 测试支撑：`ServletTestSupport`

已修复的问题：

- 修改密码后不再 POST forward 到 `/user/profile`，避免误触发资料更新。
- Servlet 只捕获 `BusinessException`，系统异常交给 `ExceptionHandlingFilter`。
- 注册缺少密码时返回表单错误，不再触发 `NullPointerException`。

## 当前已完成 Task 6

学习计划模块已完成：

- `StudyPlan` 实体
- `StudyPlanDao` / `StudyPlanDaoImpl`
- `StudyPlanService` / `StudyPlanServiceImpl`
- `PlanListServlet`
- `PlanCreateServlet`
- `PlanEditServlet`
- `PlanDeleteServlet`
- `PlanStatusServlet`
- `PlanRequestUtil`
- `plan/list.jsp`
- `plan/form.jsp`
- 回归测试：`StudyPlanServiceTest`

已实现路由：

```text
GET  /plans
GET  /plans/create
POST /plans/create
GET  /plans/edit?id=
POST /plans/edit
POST /plans/delete
POST /plans/status
```

已实现规则：

- 所有按 ID 查询、编辑、删除、状态切换都带当前 `LOGIN_USER.id`。
- `target_minutes_per_day` 范围为 1 到 1440。
- `start_date` 不能晚于 `target_date`。
- 状态只允许 `ACTIVE`、`PAUSED`、`COMPLETED`。
- 完成率只统计 `study_record.status='COMPLETED'` 的分钟数。
- 完成率按当前日期与计划日期区间计算，并上限封顶 100%。
- 计划模块默认日期来源使用 `DateTimeUtil.today()`，保持 Asia/Shanghai。

## 当前已完成 Task 7

学习记录、打卡和番茄钟模块已完成：

- `StudyRecord` 实体
- `Checkin` 实体
- `StudyRecordDao` / `StudyRecordDaoImpl`
- `CheckinDao` / `CheckinDaoImpl`
- `StudyRecordService` / `StudyRecordServiceImpl`
- `StudyTimerService` / `StudyTimerServiceImpl`
- `CheckinService` / `CheckinServiceImpl`
- `TransactionCallback` / `TransactionExecutor` / `JdbcTransactionExecutor`
- `TimerPageServlet`
- `TimerRunningServlet`
- `TimerStartServlet`
- `TimerCompleteServlet`
- `TimerCancelServlet`
- `CheckinPageServlet`
- `CheckinApiServlet`
- `ManualRecordServlet`
- `StudyRequestUtil`
- `StudyRecordResponseUtil`
- `study/timer.jsp`
- `study/checkin.jsp`
- `static/js/timer.js`
- Dashboard 已改为读取真实的今日学习、本周学习、连续打卡数据
- 回归测试：`StudyTimerServiceTest`

已实现路由：

```text
GET  /study/timer
GET  /api/study-record/running
POST /api/study-record/start
POST /api/study-record/complete
POST /api/study-record/cancel
GET  /checkin
POST /api/checkin
POST /study-record/manual
```

已实现规则：

- 番茄钟开始使用事务，并执行 `SELECT id FROM app_user WHERE id = ? FOR UPDATE` 锁定当前用户。
- 同一用户只能有一条 `RUNNING` 学习记录，重复开始返回业务冲突。
- 运行超过 24 小时的番茄钟会被自动取消，`duration_minutes=0`。
- 番茄钟完成前不能提前提交；完成时 `duration_minutes=planned_minutes`。
- 取消番茄钟写入 `CANCELLED`，有效时长为 0，不进入统计。
- `GET /api/study-record/running` 无运行中记录时返回 `data=null`。
- `timer.js` 用 `startTime`、`serverTime` 和本地经过时间计算剩余秒数，不把普通每秒递减作为真值来源。
- `POST /api/checkin` 使用服务器日期，允许没有学习记录也打卡，重复打卡依赖 `uk_checkin_user_date`。
- 手工学习记录允许不关联计划，分钟范围 1 到 720，学习日期不能晚于今天。
- 手工记录和番茄钟完成记录都会以 `status='COMPLETED'` 进入 Dashboard 学习时长统计。

## 当前已完成 Task 8

错题本模块已完成：

- `UploadedFile` 上传文件 DTO
- `WrongQuestion` 实体
- `WrongQuestionDao` / `WrongQuestionDaoImpl`
- `WrongQuestionService` / `WrongQuestionServiceImpl`
- `WrongQuestionImageStorage` / `LocalWrongQuestionImageStorage`
- `WrongListServlet`
- `WrongCreateServlet`
- `WrongEditServlet`
- `WrongDeleteServlet`
- `WrongMasteryServlet`
- `WrongImageServlet`
- `WrongRequestUtil`
- `wrong/list.jsp`
- `wrong/form.jsp`
- 回归测试：`WrongQuestionServiceTest`

已实现路由：

```text
GET  /wrong-questions
GET  /wrong-questions/create
POST /wrong-questions/create
GET  /wrong-questions/edit?id=
POST /wrong-questions/edit
POST /wrong-questions/delete
POST /wrong-questions/mastery
GET  /wrong-questions/image?id=
```

已实现规则：

- 支持文字题、图片题、文字 + 图片题；`question_text` 和图片不能同时为空。
- 图片扩展名只允许 `jpg`、`jpeg`、`png`、`webp`。
- 图片大小使用 `upload.image.maxBytes` 限制。
- 错题图片保存到 `upload.root/wrong-images`，数据库保存相对路径。
- 图片读取走 `/wrong-questions/image?id=`，会按当前 `LOGIN_USER.id` 校验错题归属。
- 列表支持 `page`、`size`、`subject`、`masteryStatus`、`keyword`。
- 编辑、删除、掌握状态更新都按 `id + user_id` 校验本人数据。
- 替换图片时，数据库更新成功后删除旧图；数据库失败或后续校验失败会清理新图片。
- 删除错题时同步删除对应图片文件。
- multipart 新增/编辑表单会把 `_csrf` 放到 action 查询参数里，避免 CSRF Filter 在 multipart 解析前取不到表单字段。

## 当前已完成 Task 9

资料中心模块已完成：

- `ResourceFile` 实体
- `ResourceFileDao` / `ResourceFileDaoImpl`
- `ResourceService` / `ResourceServiceImpl`
- `ResourceDownload`
- `ResourceFileStorage` / `LocalResourceFileStorage`
- `ResourceListServlet`
- `ResourceMineServlet`
- `ResourceUploadServlet`
- `ResourceDownloadServlet`
- `ResourceDeleteServlet`
- `ResourceRequestUtil`
- `resource/list.jsp`
- `resource/mine.jsp`
- `resource/upload.jsp`
- 回归测试：`ResourceServiceTest`

已实现路由：

```text
GET  /resources
GET  /resources/mine
GET  /resources/upload
POST /resources/upload
GET  /resources/download?id=
POST /resources/delete
```

已实现规则：

- 资料扩展名只允许 `pdf`、`doc`、`docx`、`ppt`、`pptx`、`xls`、`xlsx`、`zip`。
- 文件大小使用 `upload.resource.maxBytes` 限制。
- 上传会先保存临时文件，再在事务中插入元数据、移动到最终路径、提交；失败时清理临时和最终文件。
- 上传后资料状态为 `PENDING`。
- `/resources` 只显示 `APPROVED` 资料，支持 `page`、`size`、`keyword`、`fileType`。
- `/resources/mine` 只显示当前用户上传的资料，支持 `page`、`size`、`status`。
- 上传者只能删除自己的 `PENDING` 或 `REJECTED` 资料。
- 普通学生只能下载 `APPROVED` 资料；管理员可下载全部状态。
- 下载前会规范化路径，并确认最终路径仍在 `upload.root` 下，防止 `../` 路径穿越。
- 下载计数使用 SQL 原子递增：`download_count = download_count + 1`。
- multipart 上传表单会把 `_csrf` 放到 action 查询参数里，避免 CSRF Filter 在 multipart 解析前取不到表单字段。

## 当前已完成 Task 10

学习统计模块已完成：

- `StatisticsDao` / `StatisticsDaoImpl`
- `StatisticsService` / `StatisticsServiceImpl`
- `StatsPageServlet`
- `StatsOverviewServlet`
- `StatsDailyServlet`
- `StatsSubjectsServlet`
- `StatsCheckinsServlet`
- `StatsPlansServlet`
- `stats/index.jsp`
- `static/js/stats.js`
- 本地 ECharts 静态文件：`static/vendor/echarts/echarts.min.js`
- 回归测试：`StatisticsServiceTest`

已实现路由：

```text
GET /stats
GET /api/stats/overview
GET /api/stats/daily?days=7
GET /api/stats/subjects?range=month
GET /api/stats/checkins?days=30
GET /api/stats/plans
```

已实现规则：

- 所有统计都按当前 Session 用户过滤。
- 学习时长统计只统计 `study_record.status='COMPLETED'` 的记录。
- 今日、本周、本月时长按服务器日期聚合，周起始日为周一。
- 最近 N 天学习趋势会补齐无记录日期并填 0。
- 科目占比支持 `today`、`week`、`month` 范围，默认 `month`。
- 最近 N 天打卡会补齐每天的 `checked` 标记。
- 连续打卡若今天已打卡则从今天向前统计，否则从昨天向前统计。
- 计划完成率按当前已过计划天数计算目标分钟数，实际分钟数只统计当前计划的已完成记录，完成率上限 100%。
- 统计页使用本地 ECharts 静态资源，不依赖 CDN，并在 JS 中格式化显示为 `X 小时 Y 分钟`。

## 当前已完成 Task 11

管理后台模块已完成：

- `AdminService` / `AdminServiceImpl`
- `UserDao.findAdminPage` / `UserDao.updateStatus`
- `ResourceFileDao.findAdminPage` / `ResourceFileDao.updateReviewStatus`
- `AdminDashboardServlet`
- `AdminUsersServlet`
- `AdminResourcesServlet`
- `AdminUserStatusServlet`
- `AdminResourceStatusServlet`
- `admin/dashboard.jsp`
- `admin/users.jsp`
- `admin/resources.jsp`
- `static/js/admin.js`
- `JsonUtil` 新增 `Reader` 重载，供 JSON body 接口使用
- 回归测试：`AdminServiceTest`（12 个用例）

已实现路由：

```text
GET  /admin/dashboard
GET  /admin/users
GET  /admin/resources
POST /api/admin/users/status
POST /api/admin/resources/status
```

已实现规则：

- `/admin/*` 和 `/api/admin/*` 由 `AdminFilter` 保护，非 `ADMIN` 返回 403。
- `GET /admin/users` 支持 `page`、`size`、`keyword`、`status`，关键词匹配用户名、昵称、邮箱。
- `POST /api/admin/users/status` 只接受 `ACTIVE`、`DISABLED`，管理员不能禁用自己的账号，操作人来自 `LOGIN_USER.id`。
- `GET /admin/resources` 支持 `page`、`size`、`status`。
- `POST /api/admin/resources/status` 支持 `APPROVED`、`REJECTED`、`OFFLINE`；允许 `PENDING→APPROVED/REJECTED`、`APPROVED→OFFLINE`；拒绝时必须填写 `rejectReason`。
- 审核或下架写入 `review_user_id`（当前管理员）和 `review_time`（服务器时间），下架不删除物理文件。
- 不信任客户端传入的用户角色、审核人或当前用户 ID。

## 当前已完成 Task 12

前端收尾已完成：

- `common.css` 补齐 `btn`、`btn-primary`、`btn-danger`、`btn-sm`、`alert`、`alert-success`、`alert-danger`、`form-control`、`table`、`card`、`admin-cards` 等组件样式，使现有 JSP 类名真正生效。
- 侧边栏已包含全部九个入口：Dashboard、学习计划、番茄钟、每日打卡、错题本、资料中心、我的上传、学习统计，以及仅 `ADMIN` 可见的管理后台入口。
- 全部 POST 表单均带 `_csrf`，admin 状态接口通过 `admin.js` + `api.js` 的 `X-CSRF-Token` 头校验。
- 用户内容输出统一使用 `<c:out>`。

Task 12 没有引入 Bootstrap：项目实际使用自定义 `common.css`，本次按"补齐自定义组件样式"方案完成，未新增 Bootstrap 依赖，ECharts 仍为本地资源。

## 已验证

使用 JDK 17 执行过：

```powershell
mvn clean test
mvn clean package
```

结果：

- 65 个测试通过
- 0 failures
- 0 errors
- 已生成 `target/yantu.war`

## 环境记忆

本机全局 Java 是 JDK 8：

```text
JAVA_HOME=D:\Java8\jdk1.8.0_162
```

项目不能用 JDK 8 编译。已在工作区下载便携 JDK 17：

```text
E:\jsp\.tools\jdk17
```

`.tools/` 已加入 `.gitignore`，不要提交。

运行 Maven 前建议临时切换：

```powershell
$env:JAVA_HOME='E:\jsp\.tools\jdk17'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
```

## 已实现约定

Session：

- 登录用户：`LOGIN_USER`
- CSRF Token：`CSRF_TOKEN`
- `LOGIN_USER` 类型：`LoginUserDTO`
- `LoginUserDTO` 只保存 `id`、`username`、`nickname`、`role`

Filter 顺序：

1. `EncodingFilter`
2. `ExceptionHandlingFilter`
3. `AuthenticationFilter`
4. `AdminFilter`
5. `CsrfFilter`

CSRF：

- GET、HEAD 不校验
- POST、PUT、PATCH、DELETE 必须带 `_csrf` 或 `X-CSRF-Token`
- 不匹配返回 403

JSON：

```json
{
  "success": true,
  "code": "OK",
  "message": "操作成功",
  "data": {}
}
```

数据库用户表叫 `app_user`，不要改回 `user`。

## 下一个人要做

开发计划 Task 1 到 Task 13 已全部完成，可进入交付验收阶段：

- 按 `README.md` 的"验收清单"做手工验收（建议部署到 Tomcat 后逐项验证）。
- 若需扩展功能，遵循 `AGENTS.md` 的"后续开发风险"约束。

Task 13 新增内容：

- `src/main/resources/db/seed-dev.sql`：开发种子数据，含一个管理员、两个学生、最近 7 天 COMPLETED 学习记录、打卡、错题、四种状态的资料；密码为 BCrypt cost=12 哈希。
- `InitialAdminBootstrap`：应用启动时按 `YANTU_ADMIN_USERNAME` / `YANTU_ADMIN_PASSWORD` 环境变量自动创建初始管理员，已写入 `ApplicationContextListener`，回归测试 `InitialAdminBootstrapTest`。
- `README.md` 已完善：环境准备、MySQL 初始化、上传目录、外部配置 `-Dyantu.config`、初始管理员环境变量、构建命令、默认 URL、验收清单。

## 后续开发风险

- 所有本人数据查询必须带 `user_id` 条件。
- 所有 SQL 使用 `PreparedStatement`。
- JSP 不写 JDBC，不写复杂业务逻辑。
- JSP 输出用户内容用 `<c:out>`。
- 所有 POST 都要带 CSRF。
- 番茄钟开始要用事务和 `SELECT id FROM app_user WHERE id=? FOR UPDATE`。
- 同一用户只能有一条 `RUNNING` 学习记录。
- 取消的番茄钟不能进入统计。
- 文件上传必须校验扩展名、大小、MIME，并防路径穿越。
- 统计接口需要继续保持补齐无记录日期。
- 管理员接口不能信任客户端传入的用户角色、审核人或当前用户 ID。

## 推荐后续顺序

开发计划 Task 1 到 Task 13 已全部完成，无剩余计划任务。后续按需扩展时遵守"后续开发风险"中的安全约束。
