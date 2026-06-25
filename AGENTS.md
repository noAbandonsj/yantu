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
- 当前第一批底座、Task 5 用户中心和 Task 6 学习计划模块已经完成，下一步从 Task 7 学习记录 / 打卡 / 番茄钟开始。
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

当前已经实现用户注册、登录、退出、个人资料、修改密码、最小 Dashboard 和学习计划管理。

当前还没有实现番茄钟、打卡、手工学习记录、错题、资料、统计、后台等后续业务模块。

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

## 已验证

使用 JDK 17 执行过：

```powershell
mvn clean test
mvn clean package
```

结果：

- 20 个测试通过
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

从 Task 7 学习记录 / 打卡 / 番茄钟开始，实现：

- `StudyRecord` 实体
- `Checkin` 实体
- 学习记录、打卡、番茄钟相关 DAO / Service
- `study` 包下的学习记录、打卡、番茄钟 Servlet
- `study/dashboard.jsp` 的真实统计数据补全
- `study/timer.jsp`
- `study/checkin.jsp`
- `static/js/timer.js`
- `StudyTimerServiceTest`

Task 7 关键规则：

- 所有本人数据查询必须带当前 `LOGIN_USER.id`。
- 番茄钟开始要使用事务，并执行 `SELECT id FROM app_user WHERE id=? FOR UPDATE` 锁定当前用户。
- 同一用户只能有一条 `RUNNING` 学习记录。
- 取消的番茄钟不能进入统计。
- 手工学习记录、番茄钟完成记录才进入有效学习时长统计。
- `study_record.plan_id` 后续应允许为空；删除计划后已有学习记录要保留，按文档使用 `ON DELETE SET NULL`。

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
