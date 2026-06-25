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
- 当前第一批底座已经完成，下一步从 Task 5 用户中心开始。
- 不要跳过用户中心直接做业务模块，因为后续本人数据隔离依赖 `LOGIN_USER.id`。
- 每完成一个阶段都要运行 Maven 验证。
- 目录当前不是 Git 仓库，不能假设可以 commit。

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

当前还没有实现注册、登录、学习计划、番茄钟、错题、资料、统计、后台等真实业务模块。

## 已验证

使用 JDK 17 执行过：

```powershell
mvn clean test
mvn clean package
```

结果：

- 11 个测试通过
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

从用户中心开始，实现：

- `User` 实体
- `UserDao` / `UserDaoImpl`
- `AuthService` / `AuthServiceImpl`
- `UserService` / `UserServiceImpl`
- `LoginServlet`
- `RegisterServlet`
- `LogoutServlet`
- `ProfileServlet`
- `PasswordServlet`
- `auth/login.jsp`
- `auth/register.jsp`
- `user/profile.jsp`
- 最小版 `/dashboard` 页面和 Servlet

需要实现路由：

```text
GET  /auth/login
POST /auth/login
GET  /auth/register
POST /auth/register
POST /auth/logout
GET  /user/profile
POST /user/profile
POST /user/password
GET  /dashboard
```

注册规则：

- 用户名 4 到 30 位，只允许字母、数字、下划线
- 密码 8 到 30 位，至少包含字母和数字
- 昵称 1 到 50 位
- 邮箱可空，不为空时格式合法且唯一
- 注册固定写 `STUDENT` / `ACTIVE`
- 密码必须用 `PasswordUtil.hash()` 保存

登录规则：

- 错误用户名和错误密码统一提示“用户名或密码错误”
- 禁用用户不能登录
- 登录成功调用 `request.changeSessionId()`
- Session 写入 `LOGIN_USER`
- 更新 `last_login_time`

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

1. 用户中心和最小 Dashboard
2. 学习计划
3. 每日打卡、手工学习记录、番茄钟
4. 错题本
5. 资料中心
6. 学习统计
7. 管理后台
8. README、测试数据、最终部署说明
