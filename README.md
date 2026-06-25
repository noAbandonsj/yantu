# 研途助手

大学生考研学习管理平台，采用 JSP + Servlet + JDBC 的单体 Java Web 架构。

## 开发基线

- JDK 17
- Maven WAR
- Tomcat 10.1
- Jakarta Servlet 6.0
- MySQL 8.x
- HikariCP
- Gson
- BCrypt
- Bootstrap 5

## 当前进度

当前批次先完成项目底座：Maven 结构、配置、数据库脚本、公共工具、过滤器、错误页和基础 JSP 壳。

## 构建

```powershell
mvn clean test
mvn clean package
```

构建产物为 `target/yantu.war`。
