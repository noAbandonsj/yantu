# Spring Boot 后端部署说明

本轮只完成后端迁移，前端 Vue 3 工程暂未实现。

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
