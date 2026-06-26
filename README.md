# 研途助手

大学生考研学习管理平台。

当前仓库保留两套实现状态：

- 旧版：JSP + Servlet + JDBC 单体 Java Web 架构，代码位于根目录 `src/`。
- 新版后端：Spring Boot 3 + JWT + MyBatis-Plus 前后端分离后端，代码位于 `backend/`。
- 新版前端：Vue 3 + Vite + TypeScript + Pinia + Element Plus + ECharts，代码位于 `frontend/`。

旧版 `src/` 在新版本验收通过前保持不动；新版不迁移旧数据。

功能包括：用户注册登录、学习计划、番茄钟、每日打卡、手工学习记录、错题本、资料中心、学习统计，以及管理后台（用户管理、资料审核）。

## 旧版开发基线

- JDK 17
- Maven WAR
- Tomcat 10.1
- Jakarta Servlet 6.0
- JSP + JSTL
- JDBC + HikariCP 5.1.0
- MySQL 8.x（MySQL Connector/J 8.4.0）
- Gson 2.11.0
- BCrypt（jBCrypt 0.4，cost=12）
- SLF4J 2.0.13 / Logback 1.5.6
- Bootstrap 风格的自定义 CSS、原生 JavaScript + Fetch API、ECharts（本地）

旧版仍保持不使用 Spring Boot、不做前后端分离、不引入 Vue / React。

## 新版后端基线

- JDK 17
- Spring Boot 3.3.2
- Spring Security + JWT
- MyBatis-Plus
- MySQL 8.x
- Maven JAR

新版后端数据库使用 `yantu_assistant_v2`，表名为 `sys_user`、`study_plan`、`study_record`、`checkin`、`wrong_question`、`resource`。旧数据不迁移。

后端构建：

```powershell
cd backend
$env:JAVA_HOME='E:\jsp\.tools\jdk17'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn clean test
mvn clean package
```

## 新版前端基线

- Vue 3.4 + Vite 5 + TypeScript 5
- Pinia（状态管理）+ Vue Router 4
- Element Plus 2.7 + @element-plus/icons-vue
- ECharts 5.5
- Axios（HTTP 客户端，统一 `/api` 前缀与 JWT 拦截器）

前端通过相对路径 `/api/...` 调用后端：开发时由 `vite.config.ts` 代理到
`http://localhost:8081`；生产时由 Nginx 等反向代理转发。认证 token 存于
`localStorage`，请求拦截器自动附带 `Authorization: Bearer <token>`，响应
拦截器在 401 时清除会话并跳转登录。

前端构建：

```powershell
cd frontend
npm install
npm run build      # vue-tsc 类型检查 + vite 打包，产物在 dist/
npm run dev        # 本地开发服务器（默认 5173，代理 /api 到 8081）
```

## 主题系统

前端采用 CSS 变量驱动的多主题方案，所有颜色统一从 `frontend/src/styles/tokens.css`
中的设计令牌读取，Element Plus 的 `--el-*` 变量也映射到同一套令牌，因此切换主题
无需改动任何组件。运行时切换由 `frontend/src/stores/theme.ts` 管理（Pinia store），
当前选中主题持久化到 `localStorage`，并在 `<html data-theme="...">` 上挂载主题名。

内置两套主题：`ink`（墨韵·朱砂，浅色，默认）与 `night`（夜读，深色）。

**添加新主题只需两步，零其他改动，所有组件自动继承新主题：**

1. 在 `frontend/src/styles/tokens.css` 添加 `[data-theme='你的主题名'] { ... }` 块，
   覆盖全部令牌变量（颜色、字号、圆角、阴影，以及 `--el-*` 映射）。可参照已有的
   `ink` / `night` 块复制。
2. 在 `frontend/src/stores/theme.ts` 的 `themes` 数组加一条 `{ id, name, desc, dark }`
   并把 `id` 加入 `ThemeName` 联合类型。

完成后主题抽屉（`ThemeDrawer.vue`）会自动列出该主题供用户切换。

## 环境准备

### 1. 安装 JDK 17 与 Maven

项目需要 JDK 17 编译。本机若默认是 JDK 8，可临时切换：

```powershell
$env:JAVA_HOME='E:\jsp\.tools\jdk17'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
```

### 2. 准备 MySQL 8.x

> **注意：必须使用 MySQL 8.0+**，不兼容 MySQL 5.7（`utf8mb4_0900_ai_ci` 排序规则是 8.0 专属特性）。

创建数据库与最小权限账号：

```sql
CREATE DATABASE yantu_assistant
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

CREATE USER 'yantu'@'%' IDENTIFIED BY 'your-password';
GRANT SELECT, INSERT, UPDATE, DELETE ON yantu_assistant.* TO 'yantu'@'%';
FLUSH PRIVILEGES;
```

执行建表脚本：

```bash
mysql -u root -p < src/main/resources/db/schema.sql
```

可选：加载开发测试数据（含一个管理员、两个学生、最近 7 天学习记录与各状态资料）：

```bash
mysql -u root -p < src/main/resources/db/seed-dev.sql
```

种子账号（仅开发用，密码已用 BCrypt 哈希）：

| 用户名 | 密码 | 角色 |
|---|---|---|
| admin | Admin12345 | ADMIN |
| student1 | Student12345 | STUDENT |
| student2 | Student12345 | STUDENT（禁用） |

### 3. 创建上传目录

上传目录需位于 Tomcat 外部，应用启动时会自动创建并校验可写：

```text
D:/yantu-uploads/
├─ resources/yyyy/MM/{uuid}.{ext}
└─ wrong-images/yyyy/MM/{uuid}.{ext}
```

### 4. 准备 Tomcat 10.1

从 Apache 归档站下载 Tomcat 10.1.x Windows x64 ZIP：

```text
https://archive.apache.org/dist/tomcat/tomcat-10/
```

解压后，在 `bin/setenv.bat` 中指定 JDK 17 和外部配置路径：

```bat
set "JAVA_HOME=E:\jsp\.tools\jdk17"
set "JAVA_OPTS=%JAVA_OPTS% -Dyantu.config=D:\yantu-config\application.properties"
```

**解决 JSP 中文乱码（Windows 必做）：** 在 `Tomcat/conf/web.xml` 末尾 `</web-app>` 前添加：

```xml
<jsp-config>
    <jsp-property-group>
        <url-pattern>*.jsp</url-pattern>
        <page-encoding>UTF-8</page-encoding>
    </jsp-property-group>
</jsp-config>
```

Windows 中文系统默认编码为 GBK，Tomcat 的 JSP 编译器会用 GBK 读取 UTF-8 源文件，导致所有中文乱码。

### 5. 准备外部配置

将 `src/main/resources/application-example.properties` 复制为外部配置文件，例如 `D:/yantu-config/application.properties`，并修改数据库连接与上传根目录：

```properties
db.url=jdbc:mysql://localhost:3306/yantu_assistant?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai
db.username=yantu
db.password=your-password
db.pool.maximumPoolSize=10
upload.root=D:/yantu-uploads
upload.resource.maxBytes=20971520
upload.image.maxBytes=5242880
app.timezone=Asia/Shanghai
```

启动时通过 JVM 系统属性 `-Dyantu.config` 指定外部配置文件路径。未指定时回退到 classpath 下的 `application.properties`。

### 6. 初始管理员（可选）

应用启动时，若同时设置了以下环境变量，且数据库中不存在同名用户，会自动创建一个 `ADMIN / ACTIVE` 账号，密码使用 BCrypt cost=12 哈希：

```text
YANTU_ADMIN_USERNAME
YANTU_ADMIN_PASSWORD
```

未设置环境变量则不自动创建；日志只输出用户名，不输出明文密码。开发环境可直接使用 `seed-dev.sql` 提供的 `admin` 账号。

## 构建

```powershell
mvn clean test
mvn clean package
```

构建产物为 `target/yantu.war`。

## 部署

1. 执行 `schema.sql` 建库建表；
2. 准备最小权限数据库账号；
3. 准备外部 `application.properties` 与上传目录；
4. 设置初始管理员环境变量（可选）；
5. 将 `target/yantu.war` 放入 Tomcat 的 `webapps` 目录；
6. 在 Tomcat 启动参数中加入 `-Dyantu.config=D:/yantu-config/application.properties`；
7. 启动 Tomcat，访问默认地址。

## 默认地址

```text
http://localhost:8080/yantu/auth/login
```

## 验收清单

交付前应通过以下检查：

- 注册、登录、退出、修改密码可用；
- 学生不能访问管理后台或他人数据；
- 学习计划可完整增删改查；
- 番茄钟刷新后可恢复，重复开始返回 409；
- 取消的计时不进入统计，完成的计时正确计入；
- 每日打卡不能重复；
- 错题图片和资料上传拒绝非法类型与超限文件；
- 只有审核通过的资料可被普通学生下载；
- 统计结果与数据库聚合结果一致；
- 缺少 CSRF 的 POST 请求返回 403；
- `mvn clean test` 与 `mvn clean package` 均成功。
