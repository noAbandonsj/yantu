# Spring Boot + Vue 3 部署说明

后端迁移与前端 Vue 3 工程均已落地。本文覆盖数据库、后端、前端三部分。

## 数据库

执行新库脚本：

```powershell
mysql -u root -p < backend/src/main/resources/db/schema.sql
```

可选开发数据：

```powershell
mysql -u root -p < backend/src/main/resources/db/seed-dev.sql
```

新版本使用 `yantu_assistant_v2`，不迁移旧 JSP 版本数据。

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
