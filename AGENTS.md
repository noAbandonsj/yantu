# AGENTS.md

本文件是 `yantu`（研途助手）项目的项目记忆。后续开发者或 AI Agent 开始任务前，先读本文件，再读 `README.md`、`docs/springboot-vue3-api.md`、`docs/springboot-vue3-deployment.md`、`docs/研途助手_需求与技术设计说明书_SpringBoot_Vue3.md`。

`docs/研途助手_开发说明.md` 和 `docs/superpowers/plans/2026-06-25-yantu-assistant-development.md` 是 2026-06-26 迁移前的 JSP 单体版本文档，**仅作历史归档，不要当作当前约定**。

## 项目目标

研途助手是大学生考研学习管理平台，采用前后端分离的 Spring Boot + Vue 3 架构。

必须保持技术路线：

- JDK 17
- Spring Boot 3.3.2（REST + Spring Security + JWT）
- MyBatis-Plus 3.5.7
- MySQL 8.x
- Maven JAR（`yantu-backend-2.0.0.jar`）
- 前端：Vue 3.4 + Vite 5 + TypeScript 5
- 前端：Pinia（状态）+ Vue Router 4
- 前端：Element Plus 2.7 + @element-plus/icons-vue
- 前端：ECharts 5.5
- 前端：Axios（HTTP 客户端，统一 `/api` 前缀与 JWT 拦截器）

不要改回 JSP/Servlet/单体架构，不要引入 React 或 jQuery，不要把 JWT 换成基于 Session 的认证。

## 执行原则

- 开始执行任务前，先明确自己要做什么，明确后再动手。
- 优先按 `docs/superpowers/plans/2026-06-26-springboot-vue3-migration.md`（已完成的迁移计划）和 `docs/superpowers/plans/2026-06-27-followup-bug-fixes.md`（**待执行**的 66 项 bug 修复任务，按 P0–P3 分档）的任务顺序开发。
- 后端每完成一个 Task 都要跑 `mvn test`（当前基线 28 个用例全绿）。
- 前端每完成一个 Task 都要跑 `npm run build`（vue-tsc 类型检查 + Vite 打包）。
- 提交前先跑构建；重构要先看 `docs/.../followup-bug-fixes.md` 里是否已经列了相关项，避免重复造轮子。
- 任何对外暴露的接口（路径、参数、响应字段）变化必须同步更新 `docs/springboot-vue3-api.md`。

## 当前已完成

- 后端 12 个 controller、对应 service / mapper / entity / vo / dto 已全部落地。
- 前端 Vue 3 工程（`frontend/`）按 `docs/springboot-vue3-api.md` 契约对接全部 API。
- 数据库脚本 `backend/src/main/resources/db/schema.sql` + 种子 `seed-dev.sql`。
- 主题系统：`ink`（默认）/ `night` / `grid` / `sakura` 四套，新增主题只需在 `frontend/src/styles/tokens.css` 加 `[data-theme='x']` 块、在 `frontend/src/stores/theme.ts` 的 `themes` 数组加一项并把 id 加入 `ThemeName` 联合类型。
- 资料 / 错题图片支持图片内联（base64 data URI）的离线导出。
- 管理后台用户与资料审核、用户启停。

**最近 5 次提交：**

- `fix(checkin)`: 锁定「同日不能重复打卡」契约并统一 `todayChecked` 标志位
- `chore`: 删除原 JSP/Java 单体源码，完成 Spring Boot + Vue 3 迁移
- `fix`: 资料上传校验误报「请选择文件」
- `feat`: 仪表盘改名首页 / 打卡多次 / 错题图片查看 / md 上传 / 错题导出 HTML
- `feat`: 新增 `grid` 和 `sakura` 主题

## 已知未完成

`docs/superpowers/plans/2026-06-27-followup-bug-fixes.md` 收纳了 2026-06-26 三 agent 并行审计发现的约 70 个问题中的 66 项，**全部未勾选**。后续任务从这里挑 P0/P1 优先做：

- 计划完成率永远 0%
- 错题 / 资料的文件孤儿清理
- 番茄钟 `startTimer` 行级锁
- 24h+ 过期的 RUNNING 永久阻塞
- `planId` 越权校验
- 资料审核并发覆盖
- 登出精确删除（不清主题）

## 后端基线

- JDK 17（编译运行版本）
- Spring Boot 3.3.2
- Spring Security + JWT（jjwt 0.12.6）
- MyBatis-Plus 3.5.7
- MySQL 8.x（必须 8.0+，不兼容 5.7；`utf8mb4_0900_ai_ci` 是 8.0 专属）
- Maven JAR

数据库使用 `yantu_assistant_v2`，表名：

| 表 | 用途 |
|---|---|
| `sys_user` | 用户和管理员 |
| `study_plan` | 学习计划 |
| `study_record` | 番茄钟和手工学习记录 |
| `checkin` | 每日打卡 |
| `wrong_question` | 错题（含图片） |
| `resource` | 学习资料（含审核状态） |
| `system_setting` | 个人系统设置（科目、音乐、默认偏好、主题） |

注意：是 `sys_user` 不是 `app_user`，是 `resource` 不是 `resource_file`。

## 前端基线

- Vue 3.4 + Vite 5 + TypeScript 5
- Pinia（状态管理）+ Vue Router 4
- Element Plus 2.7 + @element-plus/icons-vue
- ECharts 5.5
- Axios（HTTP 客户端，统一 `/api` 前缀与 JWT 拦截器）

前端通过相对路径 `/api/...` 调用后端：开发时由 `vite.config.ts` 代理到
`http://localhost:8081`；生产时由 Nginx 等反向代理转发。认证 token 存于
`localStorage.accessToken`，请求拦截器自动附带 `Authorization: Bearer <token>`，响应
拦截器在 401 时清除会话并跳转登录。

主题系统：所有颜色统一从 `frontend/src/styles/tokens.css` 的设计令牌读取，Element Plus
的 `--el-*` 变量也映射到同一套令牌，切换主题无需改组件。运行时切换由
`frontend/src/stores/theme.ts`（Pinia store）管理，当前主题持久化到
`localStorage.yantu-theme`，并在 `<html data-theme="...">` 上挂载主题名。

## 已实现约定

JWT：

- 登录成功返回 `accessToken`，前端存 `localStorage`。
- 所有 `/api/**` 受保护接口要求 `Authorization: Bearer <token>`，缺失或过期返回 401。
- 不使用 Session，不用 CSRF token；Spring Security 配置放行 `/api/auth/**`，其余接口默认鉴权。

统一响应 `ApiResponse<T>`：

```json
{ "code": 200, "message": "success", "data": {}, "traceId": null }
```

分页响应 `PageResponse<T>`：字段是 `records` / `page` / `size` / `total`（不是 `items`）。

`traceId` 仅在失败响应里有值，成功响应里始终为 `null`。

## 主题系统约束

- 新增主题必须在 `frontend/src/styles/tokens.css` 加 `[data-theme='你的主题名'] { ... }` 块覆盖全部令牌变量，并同步覆盖 `--el-*` 映射。
- 同步在 `frontend/src/stores/theme.ts` 的 `themes` 数组加 `{ id, name, desc, dark }`，并把 `id` 加入 `ThemeName` 联合类型。
- `dark: true` 的主题在挂载时会把 `<html>` 的 `color-scheme` 设为 `dark`，否则 `light`。
- 默认主题 `ink`，`localStorage.yantu-theme` 缺失时回退到 `ink`。

## 环境记忆

本机全局 Java 是 JDK 8（`JAVA_HOME=D:\Java8\jdk1.8.0_162`），项目不能用 JDK 8 编译。已安装 JDK 17 到：

```text
D:\Java\jdk17
```

后端用 JDK 17 编译运行。运行时使用 `D:\Java\jdk17\bin\java.exe`。

构建与启动：

```powershell
cd backend
mvn clean test
mvn clean package          # 产物 target/yantu-backend-2.0.0.jar

# 启动方式二选一
mvn spring-boot:run        # Maven 插件直接运行
java -jar target/yantu-backend-2.0.0.jar   # 用打包后的 fat jar 运行
```

前端：

```powershell
cd frontend
npm install
npm run dev                # 开发服务器 5173
npm run build              # 类型检查 + 生产构建
```

## 下一个人要做

- 优先做 `docs/superpowers/plans/2026-06-27-followup-bug-fixes.md` 的 P0 / P1 项。
- 新功能扩展遵循下面"后续开发风险"的安全约束。
- 接口变更同步更新 `docs/springboot-vue3-api.md`，字段命名变化同步更新 `docs/研途助手_需求与技术设计说明书_SpringBoot_Vue3.md`。

## 后续开发风险

- 所有本人数据查询必须带 `user_id`（`@AuthenticationPrincipal LoginUser` 的 `id`）。
- 所有 SQL 使用 `PreparedStatement`（MyBatis-Plus 默认满足，禁止写 `${...}` 字符串拼接）。
- 不信任客户端传入的 `userId` / `role` / `status` / `reviewUserId` / `currentUserId` 等权限字段，一律从 JWT / Session 取。
- 同一用户只能有一条 `study_record.status='RUNNING'`，重复开始返回 409；`startTimer` 要用 `SELECT ... FOR UPDATE` 锁用户行。
- 取消的番茄钟（`status='CANCELLED'`）不进入学习统计；只有 `status='COMPLETED'` 计入。
- 运行超过 24h 的 `RUNNING` 记录在查询时自动标记为 `CANCELLED`。
- 错题 `content` 和图片至少存在一个；图片扩展名仅 `jpg/jpeg/png/webp`；替换图片失败要清理新文件；删除错题要同步删图片。
- 资料扩展名仅 `pdf/doc/docx/ppt/pptx/xls/xlsx/zip`；下载前规范化路径并校验仍在 `upload.root` 下，防 `../` 路径穿越；下载计数用 SQL 原子递增；下架不删物理文件。
- 资料状态机：`PENDING → APPROVED/REJECTED`，`APPROVED → OFFLINE`；拒绝必须填 `rejectReason`；普通学生只能下载 `APPROVED`；上传者只能删自己的 `PENDING/REJECTED`。
- 打卡按服务器日期生成，每天一次，依赖 `uk_checkin_user_date (user_id, checkin_date)`。
- 下载响应的 `Content-Disposition` 必须用 **RFC 5987** 的 `filename*=UTF-8''<percent-encoded>` 形式，**不能**用 Spring 6.x 默认的 `ContentDisposition.Builder.filename(String, Charset)`（它会输出 RFC 2047 邮件头格式，浏览器解析会得到乱码文件名）。当前 `WrongQuestionController.export()` 已手工拼 RFC 5987 头，新加下载接口照此办理。
- 计划完成率按已过计划天数 × 每日目标分钟数计算目标值，实际值只统计该计划 `status='COMPLETED'` 的分钟数，完成率上限 100%。
- 统计接口必须后端补齐无记录日期（前端不自行推断日期）。
- 上传文件存到 `upload.root`（默认 `D:/Java/code/project/yantu/uploads`），按 `wrong-images/yyyy/MM/{uuid}.{ext}` 或 `resources/yyyy/MM/{uuid}.{ext}` 组织，数据库只存相对路径。
- 系统设置按 `system_setting.user_id` 与当前 JWT 用户绑定；前端不传 `userId`。科目列表至少一项，默认科目必须属于科目列表；音乐只允许 `none/rain/lofi/library`；主题只允许 `ink/night/grid/sakura`。

## 历史归档（仅供参考，不要照做）

- `docs/研途助手_开发说明.md` — JSP 单体版本开发说明（已废弃，2026-06-26 随迁移删除源码）
- `docs/superpowers/plans/2026-06-25-yantu-assistant-development.md` — JSP 时代 Task 1-13 开发计划归档
