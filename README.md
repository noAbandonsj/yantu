# 研途助手

大学生考研学习管理平台。

- 后端：Spring Boot 3 + JWT + MyBatis-Plus，代码位于 `backend/`。
- 前端：Vue 3 + Vite + TypeScript + Pinia + Element Plus + ECharts，代码位于 `frontend/`。

功能包括：用户注册登录、学习计划、番茄钟、每日打卡、手工学习记录、错题本（含 HTML 导出）、资料中心、学习统计、AI 助手，以及管理后台（用户管理、资料审核、AI 配置）。

## 后端基线

- JDK 17
- Spring Boot 3.3.2
- Spring Security + JWT
- MyBatis-Plus
- MySQL 8.x
- Maven JAR

后端数据库使用 `yantu_assistant_v2`，核心表包括 `sys_user`、`system_setting`、`ai_config`、`ai_conversation`、`ai_message`、`study_plan`、`study_record`、`checkin`、`wrong_question`、`resource`。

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

内置四套主题：`ink`（默认）、`night`、`grid`、`sakura`。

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

可选：加载开发测试数据（含一个管理员、一个学生、最近 7 天学习记录与示例资料）：

```bash
mysql -u root -p < backend/src/main/resources/db/seed-dev.sql
```

已有 `yantu_assistant_v2` 数据库时，不要直接重跑 `schema.sql`。先备份数据库，再按需要执行增量脚本：

```bash
mysql -u root -p < backend/src/main/resources/db/migrate-2026-06-27-music-piano.sql
mysql -u root -p < backend/src/main/resources/db/migrate-2026-06-28-ai-direct-tools.sql
mysql -u root -p < backend/src/main/resources/db/migrate-2026-07-02-pomodoro-pause.sql
mysql -u root -p < backend/src/main/resources/db/migrate-2026-07-02-private-resources.sql
```

`migrate-2026-06-28-ai-direct-tools.sql` 会新增 AI 配置/会话/消息表，并清理上一版 AI 草稿确认功能留下的字段。
`migrate-2026-07-02-pomodoro-pause.sql` 会为 `study_record` 增加番茄钟暂停所需的
`paused_at` 和 `paused_seconds` 字段。
`migrate-2026-07-02-private-resources.sql` 会新增 `private_resource` 私有资料表，并为公共
`resource` 表增加 `source_private_resource_id`，用于从私有资料复制生成公共发布申请。

种子账号（仅开发用，密码已用 BCrypt 哈希）：

| 用户名 | 密码 | 角色 |
|---|---|---|
| admin | Admin12345 | ADMIN |
| student | Student12345 | STUDENT |

### 2.1 新电脑一键初始化数据库（推荐）

如果只需要一套空库或演示数据，Windows PowerShell 下可以直接使用项目脚本完成建库建表，默认不会删除已有数据：

```powershell
.\scripts\init-db.ps1 -RootUser root -Seed
```

脚本会提示输入 MySQL root 密码；`-Seed` 会导入演示账号和示例数据。若需要重建空库，显式增加
`-Reset`：

```powershell
.\scripts\init-db.ps1 -RootUser root -RootPassword 123456 -Seed -Reset
```

如果别人的 MySQL root 密码不是 `123456`，后端启动前可以用环境变量覆盖连接配置，无需改源码：

```powershell
$env:DB_HOST='localhost'
$env:DB_PORT='3306'
$env:DB_NAME='yantu_assistant_v2'
$env:DB_USERNAME='root'
$env:DB_PASSWORD='你的MySQL密码'
```

也可以让脚本创建最小权限应用账号：

```powershell
.\scripts\init-db.ps1 -RootUser root -Seed -CreateAppUser -AppUser yantu
$env:DB_USERNAME='yantu'
$env:DB_PASSWORD='刚才输入的应用账号密码'
```

### 2.2 迁移本机真实数据到别人电脑

如果要把你电脑里的账号、学习记录、资料、错题图片和音乐一起带到新电脑，用数据包脚本。导出包包含：

- MySQL 数据库 `yantu_assistant_v2` 的完整 dump；
- 后端上传文件目录 `uploads/`，包括资料文件和错题图片；
- 前端音乐目录 `frontend/public/audio/`，包括 `Piano_Spirited_Away.ogg`。

在你的电脑上导出：

```powershell
.\scripts\export-data-package.ps1 -RootUser root -RootPassword 123456
```

脚本会生成类似下面的文件：

```text
transfer/yantu-data-20260628-001122.zip
```

把这个 zip 和项目源码拷到对方电脑后，在对方电脑项目根目录导入：

```powershell
.\scripts\import-data-package.ps1 -PackagePath .\transfer\yantu-data-20260628-001122.zip -RootUser root -RootPassword 对方MySQL密码 -Reset
```

仓库也可以提交固定命名的虚拟开发数据包：

```text
transfer/yantu-dev-data.zip
```

其他电脑拉取仓库后可以直接导入该开发包：

```powershell
.\scripts\import-data-package.ps1 -PackagePath .\transfer\yantu-dev-data.zip -RootUser root -RootPassword 对方MySQL密码 -Reset
```

`-Reset` 会重建 `yantu_assistant_v2`，用于完整恢复你电脑的数据。导入后按对方电脑的 MySQL 密码设置后端环境变量：

```powershell
$env:DB_USERNAME='root'
$env:DB_PASSWORD='对方MySQL密码'
$env:YANTU_UPLOAD_ROOT='D:\Java\code\project\yantu\uploads'
```

音乐播放依赖 `frontend/public/audio/` 下的静态文件。导入脚本会恢复该目录；如果对方运行的是生产构建，需要导入后重新执行
`npm run build`，让音频复制到 `frontend/dist/audio/`。

> Git 提交建议：当前数据均为虚拟开发测试数据，因此允许提交固定文件 `transfer/yantu-dev-data.zip`。
> 临时导出的 `transfer/yantu-data-*.zip` 仍会被忽略，避免仓库里堆积多个重复数据包。以后如果数据包里出现真实用户数据，再改为通过网盘、U 盘或局域网单独传输。

### 3. 配置 application.yml

后端配置文件为 `backend/src/main/resources/application.yml`，按需修改数据库连接等参数。

## 源码启动（快速开始）

> ✅ 已验证：2026-06-27，Windows 11，默认 JDK 17.0.9 + Node 24 + MySQL 8.0。

### 0. 环境验证

启动前先确认三大件就绪：

```powershell
java -version               # 需要 JDK 17+
node -v && npm -v           # 需要 Node 18+
mysqladmin ping -u root -p  # 需要 MySQL 8.0+ 运行中
```

检查数据库和表是否已建好：

```bash
mysql -u root -p -e "USE yantu_assistant_v2; SHOW TABLES;"
```

预期至少输出 10 张表：`ai_config`、`ai_conversation`、`ai_message`、`checkin`、`resource`、`study_plan`、`study_record`、`sys_user`、`system_setting`、`wrong_question`。

确保端口 8081 和 5173 未被占用：

```powershell
netstat -ano | findstr ":8081 :5173"
# 无输出即端口空闲
```

### 1. 启动后端（Spring Boot，端口 8081）

```powershell
cd backend
mvn spring-boot:run
```

看到 `Started YantuApplication in X seconds` 即启动成功。

验证：

```powershell
curl -s http://localhost:8081/api/auth/login `
  -X POST -H "Content-Type: application/json" `
  -d '{"username":"admin","password":"Admin12345"}'
```

返回 `"code":200` + JWT token 即后端正常。

### 2. 启动前端（Vite，端口 5173）

```powershell
cd frontend
npm install                 # 首次或依赖变更时执行
npm run dev
```

看到 `VITE ready → Local: http://localhost:5173/` 即启动成功。

### 3. 打开浏览器

访问 **http://localhost:5173**，使用种子账号登录：

| 用户名 | 密码 | 角色 |
|--------|------|------|
| `admin` | `Admin12345` | 管理员 |
| `student` | `Student12345` | 学生 |

---

## 构建与运行（详细参考）

后端：

```powershell
cd backend
mvn clean test              # 运行测试
mvn clean package           # 打 JAR 包，产物 target/yantu-backend-2.0.0.jar
mvn spring-boot:run         # 源码直接运行（默认端口 8081）
java -jar target/yantu-backend-2.0.0.jar  # 或运行打包好的 JAR
```

前端：

```powershell
cd frontend
npm install                 # 安装依赖
npm run dev                 # 本地开发服务器（默认 5173，代理 /api 到 8081）
npm run build               # 生产构建（vue-tsc 类型检查 + vite 打包），产物在 dist/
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
- 错题本导出 HTML 文件名是「错题本.html」（非 MIME 乱码），文件可离线打开且图片内联；
- 只有审核通过的资料可被普通学生下载；
- 统计结果与数据库聚合结果一致；
- `mvn clean test`（backend）与 `npm run build`（frontend）均成功。
