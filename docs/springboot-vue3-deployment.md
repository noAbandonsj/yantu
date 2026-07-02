# Spring Boot + Vue 3 部署说明

后端迁移与前端 Vue 3 工程均已落地。本文覆盖数据库、后端、前端三部分。

## 数据库

### 空库或演示数据初始化

如果只需要空库或演示数据，推荐在 Windows PowerShell 下使用初始化脚本：

```powershell
.\scripts\init-db.ps1 -RootUser root -Seed
```

脚本默认保留已有数据库；如果数据库已存在表，会中止并提示备份。确认要重建时再显式传入
`-Reset`：

```powershell
.\scripts\init-db.ps1 -RootUser root -RootPassword 123456 -Seed -Reset
```

也可以按下面方式手动执行 SQL。

执行新库脚本：

```powershell
mysql -u root -p < backend/src/main/resources/db/schema.sql
```

可选开发数据：

```powershell
mysql -u root -p < backend/src/main/resources/db/seed-dev.sql
```

### 已有数据库升级

如果本机已经有 `yantu_assistant_v2` 数据库，不要直接重新执行 `schema.sql`。先备份数据库，再按时间顺序执行增量脚本：

```powershell
mysql -u root -p < backend/src/main/resources/db/migrate-2026-06-27-music-piano.sql
mysql -u root -p < backend/src/main/resources/db/migrate-2026-06-28-ai-direct-tools.sql
mysql -u root -p < backend/src/main/resources/db/migrate-2026-07-02-pomodoro-pause.sql
mysql -u root -p < backend/src/main/resources/db/migrate-2026-07-02-private-resources.sql
```

`migrate-2026-06-28-ai-direct-tools.sql` 用于当前 Spring AI `@Tool` 直连创建方案：它会补齐 `ai_config`、`ai_conversation`、`ai_message` 表，并删除上一版草稿确认功能遗留的 `system_setting.ai_wrong_question_save_mode`、`ai_message.structured_type`、`ai_message.structured_payload`。
`migrate-2026-07-02-pomodoro-pause.sql` 会为 `study_record` 增加番茄钟暂停所需的
`paused_at` 和 `paused_seconds` 字段。
`migrate-2026-07-02-private-resources.sql` 会新增 `private_resource` 私有资料表，并为公共
`resource` 表增加 `source_private_resource_id`，用于从私有资料复制生成公共发布申请。

新版本使用 `yantu_assistant_v2`，不迁移旧 JSP 版本数据。

### 迁移本机真实数据

如果需要把一台电脑上的真实数据迁移到另一台电脑，使用数据包脚本。数据包包含：

- MySQL 数据库完整 dump；
- `uploads/` 上传目录（资料文件、错题图片）；
- `frontend/public/audio/` 前端内置音乐文件。

源电脑导出：

```powershell
.\scripts\export-data-package.ps1 -RootUser root -RootPassword 123456
```

将生成的 `transfer/yantu-data-*.zip` 拷贝到目标电脑项目目录后导入：

```powershell
.\scripts\import-data-package.ps1 -PackagePath .\transfer\yantu-data-20260628-001122.zip -RootUser root -RootPassword 目标MySQL密码 -Reset
```

仓库也可以提交固定命名的虚拟开发数据包：

```text
transfer/yantu-dev-data.zip
```

目标电脑拉取仓库后可直接导入：

```powershell
.\scripts\import-data-package.ps1 -PackagePath .\transfer\yantu-dev-data.zip -RootUser root -RootPassword 目标MySQL密码 -Reset
```

`-Reset` 会删除并重建目标电脑上的 `yantu_assistant_v2`。导入会把音频恢复到
`frontend/public/audio/`；如果目标电脑使用 `frontend/dist/` 部署静态资源，导入后重新执行
`npm run build`。

> Git 提交建议：当前数据均为虚拟开发测试数据，因此允许提交固定文件 `transfer/yantu-dev-data.zip`。
> 临时导出的 `transfer/yantu-data-*.zip` 仍会被忽略，避免仓库里堆积多个重复数据包。以后如果数据包里出现真实用户数据，再改为通过网盘、U 盘或局域网单独传输。

## 配置

后端配置位于：

```text
backend/src/main/resources/application.yml
```

关键配置：

- `spring.datasource.url`
- `spring.datasource.username`
- `spring.datasource.password`
- `yantu.jwt.secret`
- `yantu.upload.root`

数据库连接支持环境变量覆盖，便于在别人电脑上运行而不改源码：

```powershell
$env:DB_HOST='localhost'
$env:DB_PORT='3306'
$env:DB_NAME='yantu_assistant_v2'
$env:DB_USERNAME='root'
$env:DB_PASSWORD='你的MySQL密码'
$env:YANTU_UPLOAD_ROOT='D:\Java\code\project\yantu\uploads'
```

## 构建

```powershell
cd backend
mvn clean test
mvn clean package
```

## 启动

```powershell
cd backend
mvn spring-boot:run
```

默认端口：

```text
http://localhost:8081
```

## 前端

前端工程位于 `frontend/`，基于 Vue 3 + Vite + TypeScript + Element Plus + ECharts。

### 开发模式

```powershell
cd frontend
npm install
npm run dev
```

开发服务器默认监听 `http://localhost:5173`，并在 `vite.config.ts` 中将 `/api`
代理到后端 `http://localhost:8081`，因此本地开发时前后端可分别启动、通过相对
路径 `/api/...` 通信。

### 生产构建

```powershell
cd frontend
npm run build
```

构建会先执行 `vue-tsc --noEmit` 类型检查，再由 Vite 打包，产物输出到
`frontend/dist/`。

### 部署前端

将 `frontend/dist/` 通过 Nginx 等静态服务器对外提供，并将 `/api` 反向代理到
后端 `8081` 端口，使前端相对路径请求落到后端。示例 Nginx 片段：

```nginx
server {
  listen 80;
  root /path/to/frontend/dist;

  location / {
    try_files $uri $uri/ /index.html;
  }

  location /api/ {
    proxy_pass http://127.0.0.1:8081;
    proxy_set_header Host $host;
    proxy_set_header X-Real-IP $remote_addr;
  }
}
```
