# 研途助手

大学生考研学习管理平台。

- 后端：Spring Boot 3 + JWT + MyBatis-Plus，代码位于 `backend/`。
- 前端：Vue 3 + Vite + TypeScript + Pinia + Element Plus + ECharts，代码位于 `frontend/`。

功能包括：用户注册登录、学习计划、番茄钟、每日打卡、手工学习记录、错题本、资料中心、学习统计，以及管理后台（用户管理、资料审核）。

## 后端基线

- JDK 17
- Spring Boot 3.3.2
- Spring Security + JWT
- MyBatis-Plus
- MySQL 8.x
- Maven JAR

后端数据库使用 `yantu_assistant_v2`，表名为 `sys_user`、`study_plan`、`study_record`、`checkin`、`wrong_question`、`resource`。

后端构建：

```powershell
cd backend
$env:JAVA_HOME='E:\jsp\.tools\jdk17'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn clean test
mvn clean package
```

## 前端基线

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
CREATE DATABASE yantu_assistant_v2
  DEFAULT CHARACTER SET utf8mb4
  DEFAULT COLLATE utf8mb4_0900_ai_ci;

CREATE USER 'yantu'@'%' IDENTIFIED BY 'your-password';
GRANT SELECT, INSERT, UPDATE, DELETE ON yantu_assistant_v2.* TO 'yantu'@'%';
FLUSH PRIVILEGES;
```

执行建表脚本：

```bash
mysql -u root -p < backend/src/main/resources/db/schema.sql
```

可选：加载开发测试数据（含一个管理员、两个学生、最近 7 天学习记录与各状态资料）：

```bash
mysql -u root -p < backend/src/main/resources/db/seed-dev.sql
```

种子账号（仅开发用，密码已用 BCrypt 哈希）：

| 用户名 | 密码 | 角色 |
|---|---|---|
| admin | Admin12345 | ADMIN |
| student1 | Student12345 | STUDENT |
| student2 | Student12345 | STUDENT（禁用） |

### 3. 配置 application.yml

后端配置文件为 `backend/src/main/resources/application.yml`，按需修改数据库连接等参数。

## 构建与运行

后端：

```powershell
cd backend
mvn clean test
mvn clean package          # 产物 target/yantu-backend-2.0.0.jar
mvn spring-boot:run        # 直接运行（默认端口 8081）
```

前端：

```powershell
cd frontend
npm install
npm run dev                 # 本地开发服务器（默认 5173，代理 /api 到 8081）
npm run build               # 生产构建，产物在 dist/
```

## 默认地址

```text
http://localhost:5173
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
- `mvn clean test`（backend）与 `npm run build`（frontend）均成功。
