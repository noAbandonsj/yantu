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
- 当前第一批底座、Task 5 用户中心、Task 6 学习计划模块、Task 7 学习记录 / 打卡 / 番茄钟、Task 8 错题本已经完成，下一步从 Task 9 资料中心开始。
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

当前已经实现用户注册、登录、退出、个人资料、修改密码、Dashboard 真实统计、学习计划管理、每日打卡、手工学习记录、番茄钟和错题本。

当前还没有实现资料、学习统计详情、后台等后续业务模块。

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

## 已验证

使用 JDK 17 执行过：

```powershell
mvn clean test
mvn clean package
```

结果：

- 32 个测试通过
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

从 Task 9 资料中心开始，实现：

- `ResourceFile` 实体
- `ResourceFileDao` / `ResourceFileDaoImpl`
- `ResourceService` / `ResourceServiceImpl`
- `resource` 包下的资源列表、我的上传、上传、下载、删除 Servlet
- `resource/list.jsp`
- `resource/mine.jsp`
- `resource/upload.jsp`

Task 9 关键规则：

- 资料扩展名只允许 `pdf`、`doc`、`docx`、`ppt`、`pptx`、`xls`、`xlsx`、`zip`。
- 文件大小使用 `upload.resource.maxBytes` 限制。
- 上传要先保存临时文件，再在事务中插入元数据、移动到最终路径、提交；失败时清理临时/最终文件。
- `/resources` 只显示 `APPROVED` 资料。
- `/resources/mine` 只显示当前用户上传的资料。
- 上传者只能删除自己的 `PENDING` 或 `REJECTED` 资料。
- 下载时必须规范化路径，并确认最终路径仍在 `upload.root` 下。
- 普通学生只能下载 `APPROVED`；管理员可下载全部状态。
- 下载计数要原子递增。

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
- 统计接口需要补齐无记录日期。

## 推荐后续顺序

1. 学习计划
2. 每日打卡、手工学习记录、番茄钟
3. 错题本
4. 资料中心
5. 学习统计
6. 管理后台
7. README、测试数据、最终部署说明
