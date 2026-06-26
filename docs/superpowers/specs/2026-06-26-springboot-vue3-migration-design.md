# 研途助手 Spring Boot + Vue 3 迁移设计

日期：2026-06-26

## 1. 背景与目标

当前 `E:\jsp` 项目已经完成 JSP + Servlet + JDBC 版本的功能交付。后续重构目标改为参考 `docs/研途助手_需求与技术设计说明书_SpringBoot_Vue3.md`，完整迁移到 Spring Boot + Vue 3 前后端分离架构。

本次迁移是新架构重写，不是对旧 Servlet 项目的小范围整理。旧数据不迁移，数据库按新方案重建；旧代码先保留作为业务规则参照，等新版本完成验收后再清理。

第一阶段目标是功能等价和可验收，覆盖用户、学习计划、打卡、番茄钟、错题本、资料中心、学习统计和管理后台。不在第一阶段增加消息通知、实时协作、云存储、复杂 RBAC、移动端专项适配等扩展能力。

## 2. 总体架构

仓库采用同仓双工程结构：

```text
E:\jsp
├─ backend/        Spring Boot 3.x 后端
├─ frontend/       Vue 3 + Vite 前端
├─ docs/           迁移设计、计划、接口说明、部署说明
└─ src/            旧 JSP/Servlet 实现，迁移期间暂保留作参考
```

后端负责认证授权、业务规则、事务、文件上传下载、统计聚合和 MySQL 访问。前端负责页面渲染、路由、状态管理、表单交互和 API 调用。

认证从旧版 `HttpSession + CSRF` 改为 `Spring Security + JWT`。登录成功后返回访问令牌，前端在后续请求中通过 `Authorization: Bearer <token>` 携带身份。第一阶段不实现 refresh token，访问令牌过期后跳转登录页重新登录。

## 3. 后端设计

后端使用 Spring Boot 3.x、Spring Security、JWT、MyBatis-Plus、MySQL 8.x、Maven 和 JDK 17。建议按业务模块组织代码，避免所有 Controller、Service、Mapper 平铺。

```text
backend/src/main/java/com/yantu/
├─ YantuApplication.java
├─ common/          统一响应、异常、分页、常量
├─ config/          Security、JWT、CORS、MyBatis、文件上传配置
├─ security/        登录用户、JWT 过滤器、权限工具
├─ user/            用户注册、登录、个人资料、管理端用户状态
├─ plan/            学习计划
├─ study/           打卡、番茄钟、手工学习记录
├─ wrong/           错题本
├─ resource/        资料上传、下载、审核
├─ statistics/      学习统计
└─ admin/           管理后台汇总
```

每个业务模块内部可按需拆分：

```text
controller/
service/
mapper/
entity/
dto/
vo/
```

分层规则：

- Controller 只处理 HTTP、参数绑定、状态码和响应对象。
- Service 负责业务规则、本人数据校验、事务和状态流转。
- Mapper 只负责 SQL 和数据持久化。
- 学生侧接口不接收前端传入的 `userId` 作为权限依据，当前用户 ID 必须来自 JWT。
- 管理员接口不能信任前端传入的角色、审核人或当前用户信息。

## 4. 接口边界

接口统一以 `/api` 为前缀，响应格式统一：

```json
{
  "code": 200,
  "message": "success",
  "data": {},
  "traceId": null
}
```

核心接口第一版如下：

```text
POST   /api/auth/register
POST   /api/auth/login
GET    /api/users/me
PUT    /api/users/me
PUT    /api/users/password

GET    /api/plans
POST   /api/plans
PUT    /api/plans/{id}
DELETE /api/plans/{id}
PATCH  /api/plans/{id}/status

POST   /api/checkins
GET    /api/checkins/recent
GET    /api/study-records/running
POST   /api/study-records/timer/start
POST   /api/study-records/timer/complete
POST   /api/study-records/timer/cancel
POST   /api/study-records/manual

GET    /api/wrong-questions
POST   /api/wrong-questions
PUT    /api/wrong-questions/{id}
DELETE /api/wrong-questions/{id}
PATCH  /api/wrong-questions/{id}/mastery

GET    /api/resources
GET    /api/resources/mine
POST   /api/resources
GET    /api/resources/{id}/download
DELETE /api/resources/{id}

GET    /api/statistics/overview
GET    /api/statistics/daily
GET    /api/statistics/subjects
GET    /api/statistics/checkins
GET    /api/statistics/plans

GET    /api/admin/dashboard
GET    /api/admin/users
PATCH  /api/admin/users/{id}/status
GET    /api/admin/resources
PATCH  /api/admin/resources/{id}/status
```

HTTP 状态约定：

- 400：参数错误。
- 401：未登录或 Token 无效。
- 403：权限不足。
- 404：资源不存在。
- 409：状态冲突，例如重复打卡、已有运行中的番茄钟。
- 500：系统异常。

生产响应不得暴露 SQL、堆栈、数据库密码、完整 Token、物理文件路径或文件正文。

## 5. 数据库设计

新版本重建数据库表，不兼容旧 `app_user`、`resource_file` 等表名，也不迁移旧数据。表名采用 Spring Boot + Vue 3 设计文档中的新命名：

```text
sys_user
study_plan
checkin
study_record
wrong_question
resource
```

核心字段：

```text
sys_user(
  id,
  username,
  password_hash,
  nickname,
  email,
  avatar,
  role,
  status,
  last_login_at,
  created_at,
  updated_at
)

study_plan(
  id,
  user_id,
  title,
  subject,
  daily_target_minutes,
  start_date,
  target_date,
  status,
  remark,
  created_at,
  updated_at
)

study_record(
  id,
  user_id,
  plan_id,
  subject,
  record_type,
  status,
  planned_minutes,
  start_time,
  end_time,
  duration_minutes,
  study_date,
  remark,
  created_at,
  updated_at
)

checkin(
  id,
  user_id,
  checkin_date,
  study_minutes,
  remark,
  created_at
)

wrong_question(
  id,
  user_id,
  subject,
  title,
  content,
  answer,
  analysis,
  image_url,
  mastery_status,
  difficulty,
  created_at,
  updated_at
)

resource(
  id,
  title,
  category,
  description,
  original_name,
  storage_path,
  file_size,
  file_type,
  uploader_id,
  status,
  reject_reason,
  reviewer_id,
  reviewed_at,
  download_count,
  created_at,
  updated_at
)
```

约束和索引：

- `sys_user.username` 唯一。
- `sys_user.email` 可空；非空时唯一。
- `checkin(user_id, checkin_date)` 唯一。
- 学生业务表按 `user_id + status/date` 建常用索引。
- 资料按 `status + created_at`、`uploader_id + created_at` 建索引。
- 学习记录只统计 `status = COMPLETED` 的有效分钟数。
- 资料下载计数使用 SQL 原子递增。

打卡表保留 `study_minutes` 字段，但第一阶段不让用户手动填写。后端根据当天已完成学习记录汇总返回该值，避免打卡时长和学习记录双写不一致。

## 6. 前端设计

前端使用 Vue 3、Vite、TypeScript、Vue Router、Pinia、Axios、Element Plus 和 ECharts。

```text
frontend/src/
├─ api/              Axios 实例和各模块 API
├─ assets/
├─ components/       通用表格、分页、上传、状态标签
├─ layouts/          登录布局、主应用布局
├─ router/           路由和权限守卫
├─ stores/           auth、user、app
├─ utils/            时间、文件大小、错误提示
└─ views/
   ├─ auth/
   ├─ dashboard/
   ├─ plan/
   ├─ study/
   ├─ wrong/
   ├─ resource/
   ├─ statistics/
   └─ admin/
```

页面路由：

```text
/login
/register
/dashboard
/plans
/checkin
/pomodoro
/wrong-questions
/resources
/resources/mine
/statistics
/profile
/admin/dashboard
/admin/users
/admin/resources
```

前端职责：

- 登录后保存 JWT 和当前用户基础信息。
- Axios 统一添加认证头并处理 401 跳转。
- 路由守卫判断是否登录和是否管理员。
- 表单校验只用于体验，最终以后端校验为准。
- 上传资料和错题图片使用 `multipart/form-data`。
- ECharts 只展示后端已经补齐的统计数据，不在前端推断日期。
- 番茄钟页面以服务端 `startTime`、`serverTime`、`plannedMinutes` 为真值，刷新或休眠后重新校准。

视觉方向采用学习工作台：左侧导航、顶部用户区、内容区。学生侧突出计划、今日学习、番茄钟和统计；管理员侧突出表格筛选、资料审核和用户状态管理。

## 7. 安全与文件

安全规则：

- 密码使用 BCrypt 保存。
- 注册固定创建 `STUDENT/ACTIVE`，忽略前端传入的角色和状态。
- 登录成功更新最后登录时间。
- 管理员接口使用角色校验，学生不能访问后台接口。
- 学生所有业务查询和修改必须绑定当前登录用户 ID。
- 日志不输出明文密码、数据库密码、完整 Token、文件正文。

文件规则：

- 上传目录位于后端应用外部，由配置项指定。
- 数据库只保存相对路径或可控 URL。
- 错题图片允许 `jpg`、`jpeg`、`png`、`webp`。
- 资料允许 `pdf`、`doc`、`docx`、`ppt`、`pptx`、`xls`、`xlsx`、`zip`。
- 上传校验扩展名、大小和 MIME。
- 下载前执行路径规范化，确认最终路径仍位于上传根目录下。
- 资料审核下架不立即删除物理文件；用户删除允许删除的个人资料时同步清理文件。

## 8. 测试与验收

后端测试重点：

- 注册、登录、密码加密、禁用用户不能登录。
- JWT 无效、未登录、学生访问管理员接口。
- 学习计划本人数据隔离和状态切换。
- 番茄钟同一用户只能有一条运行记录，完成/取消状态正确。
- 重复打卡返回冲突。
- 错题和资料文件路径安全。
- 资料审核状态流转。
- 统计只计算 `COMPLETED` 学习记录，并补齐无记录日期。

前端测试重点：

- 路由守卫。
- Axios 认证头和 401 处理。
- 表单校验。
- 番茄钟剩余时间计算。
- 统计图空数据和正常数据渲染。

验收流程：

1. 注册学生并登录。
2. 创建学习计划。
3. 启动、刷新恢复并完成番茄钟。
4. 完成每日打卡。
5. 新增、筛选、修改错题。
6. 上传资料。
7. 管理员审核资料。
8. 学生下载已审核资料。
9. 查看学习统计。
10. 管理员禁用用户并验证该用户不能继续使用。

构建验证：

```powershell
cd backend
mvn clean test
mvn clean package

cd ..\frontend
npm install
npm run lint
npm run build
```

进入代码实现阶段后，涉及后端代码提交前再按实际工程运行对应验证。

## 9. 实施顺序

1. 新建 `backend/`，完成 Spring Boot 基础工程、配置、统一响应、异常、JWT、安全框架。
2. 建立新数据库 DDL 和开发种子数据。
3. 实现用户认证和个人资料模块。
4. 实现学习计划模块。
5. 实现学习记录、番茄钟和打卡模块。
6. 实现错题本模块。
7. 实现资料中心和管理员审核模块。
8. 实现统计模块和管理后台汇总。
9. 新建 `frontend/`，完成登录、主布局、路由、Pinia、Axios。
10. 按模块接入真实 API 页面。
11. 完成端到端验收、README 和部署说明。
12. 新版本验收后再清理旧 `src/` 和旧 WAR 构建配置。

## 10. 风险与处理

- 技术路线改变较大：通过保留旧代码和旧开发说明，逐模块对照业务规则。
- 数据库重建导致旧数据不可用：已确认不处理旧数据迁移。
- JWT 与 Session 语义不同：第一阶段不做 refresh token，降低复杂度。
- 前后端接口容易漂移：先以本设计和后续接口文档为契约，再实现页面。
- 文件上传安全容易遗漏：上传、下载、删除都必须经过路径规范化和权限校验。
- 统计口径容易和旧版不一致：明确只统计 `COMPLETED` 学习记录，由后端补齐日期。
