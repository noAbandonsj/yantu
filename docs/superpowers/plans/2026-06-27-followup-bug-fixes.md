# 后续 Bug 修复 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 修复 2026-06-26 三 agent 并行代码审计发现的所有问题（约 70 个，按 ROI 分为 P0–P3 四档）。

**Architecture:** 全部在当前 Spring Boot 3 + Vue 3 架构内增量修复，不引入新依赖、不破坏现有契约；UI 改动遵守现有 Element Plus + CSS 变量约定。安全、部署相关问题不在本计划范围。

**Tech Stack:** JDK 17、Spring Boot 3.3.2、MyBatis-Plus 3.5.7、Spring Security + JWT、Vue 3.4 + Vite 5 + TypeScript 5、Element Plus 2.7、Pinia、Vue Router 4。

---

## 背景

2026-06-26 由 3 个并行 agent 各自独立审计：
- 后端功能 bug 审计（Java 全部 12 个 controller/service）
- 前端功能 + UX 审计（8 个 view + 4 个 composable/store/router/axios）
- 端到端用户流审计（5 类典型用户流）

总计发现约 70 个独立问题，本计划收纳其中**对功能正确性或存储有直接影响的项**，UX 改进类仅保留影响面最广的。其余 UX 改进项未纳入，待下个迭代评估。

### 审计来源标识
本计划中每条问题标注 agent 来源：
- **B** = 后端功能审计 agent
- **F** = 前端功能 + UX 审计 agent
- **E** = 端到端用户流审计 agent
- 多个字母表示多 agent 独立确认（高置信）

### 多 agent 确认的"高置信"问题清单
- **S1** 计划完成率永远 0%（B+F+E，3/3）
- **S2** 番茄钟 startTimer 缺行级锁（B+E，2/3）
- **S3** 24h+ 过期 RUNNING 永久阻塞（B+E，2/3）
- **S4** planId 越权（B+E，2/3）
- **S5** 错题图片替换/删除 旧图残留（B+E，2/3）
- **S6** 错题/资料 上传失败新图不清理（B+E，2/3）
- **S10** 登出 `localStorage.clear()` 把主题也清掉（F+E，2/3）
- **S7** 资料审核无锁后写覆盖（B，1/3）
- **S8** 错题本 subject 过滤前后端语义不匹配（F，1/3）
- **S9** 前端 `PlanProgress.progress` 字段名错（F，1/3）
- **S11** 前端 API 接口字段与后端 VO 不一致（F，1/3）
- **S12** CSS 注释语法错误导致"方眼"主题可能失效（F，1/3）
- **S13** 资料下载后端没返回 Content-Disposition（E，1/3）
- **S14** 错题图片上传未校验 5MB 大小限制（E，1/3）
- **S15** 番茄钟 `recompute()` 不读后端 `serverTime`（F，1/3）

---

## 全局约束

- **不在本计划范围**：安全加固、CI/CD、Nginx、JWT refresh token、ABAC 等扩展能力。
- **修任何后端 service 改动都要补单元测试**，测试基线 27 个不能降。
- **修任何前端 view 改动都要手测真实用户流一遍**（参见末尾"验证"）。
- **行为可观察**：每个 P0/P1 任务都要在 `app.log.out` 或 UI 上留下可被验证的痕迹。
- **不动 JSP 旧版**：`AGENTS.md` 已声明该目录为只读历史档案，不重新引入。

---

## 优先级划分

| 档位 | 含义 | 预计工时 |
|---|---|---|
| **P0** | 数据正确性、存储泄漏、并发安全；立即修 | 0.5 天 |
| **P1** | 业务规则违反、UX 严重痛点；本周修 | 1 天 |
| **P2** | 跨时区、契约错位、通用 UX 模式 | 2–3 天 |
| **P3** | 体验打磨、错误处理统一、loading/空态补齐 | 3–5 天 |

---

# P0：立即修

## Task 1: 修复计划完成率永远 0%

**Files:**
- Modify: `backend/src/main/java/com/yantu/statistics/service/StatisticsService.java:87-92`
- Modify: `backend/src/main/java/com/yantu/statistics/vo/PlanProgressResponse.java`
- Modify: `frontend/src/api/statistics.ts:33-39`
- Modify: `backend/src/test/java/com/yantu/statistics/service/StatisticsServiceTest.java`

**问题：** 后端 `StatisticsService.plans()` 写死 `new PlanProgressResponse(..., 0)`；前端 `PlanProgress` 接口字段名写 `progress`，与后端 `progressPercent` 不一致。审计编号 **S1**（B+F+E）。

**变更：**
1. `StatisticsService.plans(userId)`：遍历当前用户的 ACTIVE/PAUSED 计划，按 `(studyDate, planId)` 聚合 COMPLETED 记录的 `duration_minutes`，按 AGENTS.md 公式 `min(100, actual / (dailyTargetMinutes * max(已过天数, 1)) * 100)` 计算完成率（上限 100%，分母最小 1 避免除 0）。
2. `PlanProgressResponse` 字段名 `progressPercent` 保持不变。
3. 前端 `PlanProgress.progress` → `progressPercent`。
4. `StatisticsServiceTest` 补 2 个用例：① 有部分完成 → 真实百分比；② 0 完成 → 0%。

**验证：**
```bash
mvn -f backend/pom.xml test
# 期望 27 → 29 通过
```
启动后端，登录 → 进 `/statistics` → "计划进度"卡片应显示真实百分比。

- [ ] 后端实现 `plans()` 完成率公式
- [ ] 前端 `PlanProgress` 字段名修正
- [ ] 测试用例 2 个
- [ ] `mvn test` 全绿

---

## Task 2: 文件孤儿清理（错题+资料）

**Files:**
- Modify: `backend/src/main/java/com/yantu/wrong/service/WrongQuestionService.java:65-90, 130-160`
- Modify: `backend/src/main/java/com/yantu/resource/service/ResourceService.java:71-130`
- Modify: `backend/src/main/java/com/yantu/wrong/service/WrongQuestionServiceTest.java`
- Modify: `backend/src/test/java/com/yantu/resource/service/ResourceServiceTest.java`

**问题：** 两类文件生命周期都有问题：
- 错题/资料上传：`transferTo` 在 `insert` 之前；DB 失败时磁盘文件残留（**S6**）
- 错题更新替换图片：新图写入后旧图从不删除（**S5**）
- 错题/资料删除：只删 DB 行，不删磁盘文件（**S5**）

**变更（统一模式：先 DB 后磁盘，失败清理）：**
1. **错题** `create/update`：先 `insert/updateById` 拿到稳定 id，再写新图；DB 失败/异常时 `Files.deleteIfExists(newFile)`。
2. **错题** `update` 替换图：DB 更新成功后 `Files.deleteIfExists(oldFile)`。
3. **错题** `delete`：DB 删除成功后 `Files.deleteIfExists(image)`；如删图失败仅记日志不抛异常。
4. **资料** `upload`：先 `transferTo` 到 `uploads/resources/.tmp/{uuid}`，`insert` 成功后再 `Files.move` 到最终路径；任一失败 `Files.deleteIfExists`。
5. **资料** `deleteMine`：DB 删成功后 `Files.deleteIfExists(storageFile)`。
6. 抽象 `FileUtil.deleteQuietly(Path)` 工具方法，吞 IOException 只 log。

**验证：**
- `mvn test` 全绿
- 单元测试新增 3 个用例：错题更新换图旧图被删、错题删除图被删、资料上传失败不留 tmp
- 启动后端，手工跑一遍：上传错题图 → 编辑换图 → 看磁盘旧图消失；上传资料 → 故意制造 DB 失败（mock mapper 抛异常） → 看磁盘 .tmp 消失

- [ ] 错题 create/update/delete 改写
- [ ] 资料 upload/delete 改写
- [ ] `FileUtil.deleteQuietly` 工具方法
- [ ] 测试用例 3 个
- [ ] `mvn test` 全绿
- [ ] 手动跑一遍真实用户流验证

---

## Task 3: 番茄钟 startTimer 加行级锁

**Files:**
- Modify: `backend/src/main/java/com/yantu/study/service/StudyService.java:50-67`
- Modify: `backend/src/main/java/com/yantu/study/mapper/SysUserMapper.java`（如不存在）
- Modify: `backend/src/test/java/com/yantu/study/service/StudyServiceTest.java`

**问题：** `startTimer` 在 `@Transactional` 内只 `findRunning()`（普通 SELECT），不锁用户。并发两次调用都可过校验，DB 出现两条 RUNNING。直接违反 `AGENTS.md` 硬约束。审计编号 **S2**（B+E）。

**变更：**
1. 新增 `SysUserMapper.selectForUpdate(Long id)` 自定义方法，SQL 为 `SELECT id FROM sys_user WHERE id = ? FOR UPDATE`（`@Select` 注解或 `*.xml` 均可）。
2. `StudyService.startTimer` 入口先 `userMapper.selectForUpdate(userId)`，再 `findRunning(userId)`，再 `recordMapper.insert(...)`。
3. 测试：mock `userMapper.selectForUpdate` 后并发模拟（2 次调 `startTimer` 串行执行同事务）→ 第二次应抛 409。

**验证：**
- `mvn test` 全绿
- 写一个 ThreadPoolExecutor 并发 2 个线程同时 `startTimer`，断言最终 DB 中 RUNNING 只有 1 条（用临时 H2 或用 Mockito 验证调用顺序）

- [ ] `SysUserMapper.selectForUpdate` 实现
- [ ] `StudyService.startTimer` 加锁
- [ ] 并发测试用例
- [ ] `mvn test` 全绿

---

# P1：本周修

## Task 4: 24h+ 过期 RUNNING 永久阻塞修复

**Files:**
- Modify: `backend/src/main/java/com/yantu/study/service/StudyService.java:36-67`
- Modify: `backend/src/test/java/com/yantu/study/service/StudyServiceTest.java`

**问题：** 24h 自动取消只发生在 `running()` 读路径里。`startTimer` 不清理过期 → 用户两天前开过番茄钟关浏览器，今天再点开始直接 409，必须先刷新页面触发 `loadRunning` 才能解锁。审计编号 **S3**（B+E）。

**变更：**
1. 抽出 `StudyService.autoCancelStale(userId)` 私有方法：找 `status='RUNNING' AND start_time < now-24h` 的记录 → 改 CANCELLED → `duration_minutes=0`。
2. `startTimer` 入口第一步先调 `autoCancelStale(userId)`，再 `userMapper.selectForUpdate`，再 `findRunning`。
3. `running()` 内部仍可保留 `autoCancelStale` 调用（保持原有行为），或者改用 `@Transactional(readOnly=true)` 调用 `autoCancelStale`（注意隔离）。

**验证：**
- 测试新增：mock recordMapper 让 `findRunning` 返回 1 条 25h 前的 RUNNING → 调 `startTimer` → 断言该条变 CANCELLED、新 RUNNING 插入成功。
- 手动：手工插一条 25h 前的 RUNNING，调 `POST /api/study-records/timer/start` 不应 409。

- [ ] `autoCancelStale` 私有方法
- [ ] `startTimer` 入口调用
- [ ] 测试用例 1 个
- [ ] `mvn test` 全绿

---

## Task 5: planId 越权校验

**Files:**
- Modify: `backend/src/main/java/com/yantu/study/service/StudyService.java:50-110`
- Modify: `backend/src/test/java/com/yantu/study/service/StudyServiceTest.java`

**问题：** `startTimer` 和 `manual` 直接 `setPlanId(request.planId())`，不验证 plan 是否属于当前 user。A 拿 B 的 planId 会让 A 的学习记录绑到 B 的计划，且 FK 抛 500。审计编号 **S4**（B+E）。

**变更：**
1. 注入 `StudyPlanMapper`。
2. `startTimer`：若 `request.planId() != null`，调 `planMapper.selectOne(new LambdaQueryWrapper<StudyPlan>().eq(id, planId).eq(userId, userId))`；为 null 抛 `BusinessException(404, "计划不存在")`。
3. `manual` 同上。

**验证：**
- 测试：A 调 `startTimer(planId=<B 的 plan>)` → 抛 404 "计划不存在"。

- [ ] `StudyPlanMapper` 注入
- [ ] `startTimer` / `manual` 校验
- [ ] 测试用例 1 个
- [ ] `mvn test` 全绿

---

## Task 6: 资料审核并发覆盖

**Files:**
- Modify: `backend/src/main/java/com/yantu/resource/service/ResourceService.java:133-151`
- Modify: `backend/src/main/resources/mapper/ResourceFileMapper.xml`（如使用 XML）或新增 mapper 自定义方法
- Modify: `backend/src/test/java/com/yantu/resource/service/ResourceServiceTest.java`

**问题：** `review` 无 `SELECT FOR UPDATE` 也无 `WHERE status=原状态` 条件更新。两个管理员并发审核同一资源后写覆盖先写；`reviewerId` 也错位。审计编号 **S7**（B）。

**变更：**
1. 注入 `JdbcTemplate` 或写自定义 `updateStatusIfMatch(id, expectedStatus, newStatus, ...)` mapper 方法。
2. `review` 入口先 `SELECT ... FOR UPDATE` 锁当前资源行（需在 mapper 加 `selectForUpdate`）。
3. 状态机校验通过后做条件 UPDATE：`UPDATE resource SET status=?, reviewer_id=?, reviewed_at=?, reject_reason=? WHERE id=? AND status=?`，`expectedStatus` 取当前读到的状态。
4. `affected rows == 0` 抛 409 "状态已变更，请刷新重试"。

**验证：**
- 测试：mock 让 UPDATE 返回 0 → 抛 409。
- 手动：两个管理员浏览器同审核一条 PENDING 资源。

- [ ] mapper `selectForUpdate` + 条件 UPDATE
- [ ] `review` 加锁 + 条件更新
- [ ] 测试用例 1 个
- [ ] `mvn test` 全绿

---

## Task 7: 登出精确删除（不改主题）

**Files:**
- Modify: `frontend/src/stores/auth.ts:20-25`

**问题：** `auth.clear()` 用 `localStorage.clear()` 把 `yantu-theme`（Pinia theme store 用 `STORAGE_KEY = 'yantu-theme'`）也清掉，主题被悄悄重置回默认。审计编号 **S10**（F+E）。

**变更：**
```ts
clear() {
  this.token = ''
  this.role = ''
  this.nickname = ''
  localStorage.removeItem('accessToken')
  localStorage.removeItem('role')
  localStorage.removeItem('nickname')
}
```

**验证：**
- 手动：选"夜读"主题 → 退出 → 再登录 → 主题应保持"夜读"。

- [ ] `auth.clear()` 精确删除
- [ ] 手动验证

---

## Task 8: 错题图片上传 size 校验

**Files:**
- Modify: `backend/src/main/java/com/yantu/wrong/service/WrongQuestionService.java`（构造器加 `@Value`）
- Modify: `backend/src/main/resources/application.yml`（已存在 `image-max-bytes: 5242880`）
- Modify: `backend/src/test/java/com/yantu/wrong/service/WrongQuestionServiceTest.java`

**问题：** `application.yml` 定义了 `image-max-bytes: 5242880`（5MB）但 `WrongQuestionService.storeImage` 从不读，被 20MB multipart 兜住。审计编号 **S14**（E）。

**变更：**
1. `WrongQuestionService` 构造器加 `@Value("${yantu.upload.image-max-bytes}") long imageMaxBytes`。
2. `storeImage` 入口 `if (image.getSize() > imageMaxBytes) throw new BusinessException(413, "图片超过 5MB")`。
3. 同样适用于 `ResourceService.upload`（已部分实现但确认 maxBytes 注入到位）。
4. 同步加 `GlobalExceptionHandler` 拦截 `MaxUploadSizeExceededException` → 413（见 Task 14）。

**验证：**
- 上传 6MB 图 → 413 "图片超过 5MB"。
- `mvn test` 全绿。

- [ ] `WrongQuestionService` 注入 maxBytes
- [ ] `storeImage` 校验
- [ ] 测试用例 1 个
- [ ] `mvn test` 全绿

---

# P2：下迭代

## Task 9: 前端 API 接口与后端 VO 字段对齐

**Files:**
- Modify: `frontend/src/api/study.ts:12-25`（加 `serverTime`）
- Modify: `frontend/src/api/wrongQuestions.ts:10-22`（删 `userId/createdAt`，按后端 VO 调整）
- Modify: `frontend/src/api/plans.ts:3-13`（删 `userId`，按后端 VO 调整）
- Modify: `frontend/src/api/statistics.ts:33-39`（配合 Task 1 已修 `PlanProgress`）

**问题：** 多处 TS interface 与后端 VO 字段不一致：
- `StudyRecord` 缺 `serverTime`
- `WrongQuestion` 多 `userId/createdAt`
- `Plan` 多 `userId`
- 编译不报错，运行时拿到 undefined 埋雷

审计编号 **S11**（F）。

**变更：**
对每个接口，按后端 VO 字段（`StudyRecordResponse.java`、`WrongQuestionResponse.java`、`PlanResponse.java`）逐一核对。多余字段删；缺失字段加。

**验证：**
- `npm run build` 仍成功（TS 编译不报缺字段）。
- 前端所有 `row.xxx` 取值与后端实际响应字段一一对应。

- [ ] `StudyRecord` 加 `serverTime`
- [ ] `WrongQuestion` 对齐后端 VO
- [ ] `Plan` 对齐后端 VO
- [ ] `npm run build` 通过

---

## Task 10: 资料下载 Content-Disposition

**Files:**
- Modify: `backend/src/main/java/com/yantu/resource/controller/ResourceController.java:57-61`

**问题：** 资料下载后端不返回 `Content-Disposition`，浏览器保存为 `resource-5.bin` 或扩展名错乱，原文件名丢失。审计编号 **S13**（E）。

**变更：**
```java
ContentDisposition cd = ContentDisposition.attachment()
    .filename(resource.getOriginalName(), StandardCharsets.UTF_8)
    .build();
return ResponseEntity.ok()
    .header(HttpHeaders.CONTENT_DISPOSITION, cd.toString())
    .header(HttpHeaders.CONTENT_TYPE, "application/octet-stream")
    .body(new FileSystemResource(target));
```

**验证：**
- 下载一个 PDF → 浏览器保存对话框显示原文件名 + .pdf 扩展名。

- [ ] controller 加 Content-Disposition
- [ ] 手动验证

---

## Task 11: 番茄钟 `serverTime` 锚定（跨时区修复）

**Files:**
- Modify: `frontend/src/composables/usePomodoro.ts:29-34`
- Modify: `frontend/src/api/study.ts:12-25`（配合 Task 9 加 `serverTime`）

**问题：** 番茄钟本地倒计时用 `Date.parse(running.startTime)` + `Date.now()` 计算剩余秒数。后端返回的 `serverTime`（专门给前端用的服务端"现在"）被忽略。跨时区用户倒计时完全错。审计编号 **S15**（F）。

**变更：**
1. `StudyRecord` 接口加 `serverTime: string`。
2. `recompute()` 改为：
   ```ts
   const serverNow = new Date(running.value.serverTime).getTime()
   const elapsed = Math.floor((Date.now() - clientFetchedAt + (serverNow - clientFetchedAt)) / 1000)
   ```
   简化版：把 `serverTime` 存为锚点，每次 tick 用 `Date.now() - clientFetchedAt + (serverNow - clientFetchedAt)`。
3. `loadRunning` 成功时记录 `clientFetchedAt = Date.now()`。
4. `visibilitychange` 事件触发时立即 `recompute()`，避免浏览器 throttle 导致 1s tick 漂移。

**验证：**
- 把系统时区改到 America/New_York，服务器 Asia/Shanghai 不变。开 1 分钟番茄钟 → 倒计时应在 60s 倒计时到 0。

- [ ] `StudyRecord` 加 `serverTime`
- [ ] `recompute()` 改用锚点
- [ ] `visibilitychange` 重算
- [ ] 手动跨时区验证

---

## Task 12: 打卡跨时区日期错位

**Files:**
- Modify: `frontend/src/views/study/CheckinView.vue:42-43`

**问题：** 前端 `today = new Date().toISOString().slice(0, 10)` 是 UTC 日期；后端 `LocalDate.now()` 是 Asia/Shanghai。早上 0–8 点两者差 1 天，按钮禁用状态错位。审计编号 **(E 报告的"问题 2")**。

**变更：**
方案 A：前端用 `Intl.DateTimeFormat('sv-SE', { timeZone: 'Asia/Shanghai' }).format(new Date())` 取上海日期（瑞典格式 `YYYY-MM-DD`）。

方案 B：后端 `CheckinResponse` / `OverviewResponse` 增 `serverDate` 字段，前端用之。

优先方案 B（一劳永逸），但工作量大；本任务先方案 A。

**验证：**
- 凌晨 0–8 点时段（系统时间设为 7:00 上海），按钮状态与后端 `todayChecked` 一致。

- [ ] 改 `today` 计算
- [ ] 手动验证

---

## Task 13: 列表页筛选分页归零（6 处通用）

**Files:**
- Modify: `frontend/src/views/plan/PlanListView.vue:11-23`
- Modify: `frontend/src/views/resource/ResourceListView.vue:10-18`
- Modify: `frontend/src/views/resource/MyResourcesView.vue:10-19`
- Modify: `frontend/src/views/wrong/WrongQuestionView.vue:11-25`
- Modify: `frontend/src/views/admin/AdminUsersView.vue:7-16`
- Modify: `frontend/src/views/admin/AdminResourcesView.vue:7-15`

**问题：** 筛选条件变化时 `query.page` 还停在旧值，触发"列表突然空白"。

**变更：**
- 每个列表页：抽出 `setFilter()`，每次改筛选都 `query.page = 1; load()`。
- 或全局 mixin：监听 `query` 的 `keyword/subject/status` 字段变化 → 自动 `query.page = 1`。

**验证：**
- 在第 5 页改任意筛选条件 → 列表自动回到第 1 页且有数据。

- [ ] 6 个列表页修改
- [ ] 手动验证 6 处

---

# P3：质量收尾

## Task 14: GlobalExceptionHandler 补 4 种异常映射

**Files:**
- Modify: `backend/src/main/java/com/yantu/common/exception/GlobalExceptionHandler.java`

**问题：** 当前缺 4 个常用异常映射，全部 500：
- `DataIntegrityViolationException` → 应 409
- `MaxUploadSizeExceededException` → 应 413
- `MethodArgumentTypeMismatchException` → 应 400
- `HttpMessageNotReadableException` → 应 400

**变更：** 补 4 个 `@ExceptionHandler`，每个返回对应的 `ApiResponse.failure(status, message, traceId)`。

**验证：**
- 上传 25MB PDF → 413 而非 500。
- 调 `?days=abc` → 400 而非 500。
- 故意构造唯一键冲突 → 409 而非 500。

- [ ] 4 个 `@ExceptionHandler` 方法
- [ ] 手动验证 4 类

---

## Task 15: JWT 401 软跳 + 草稿保护

**Files:**
- Modify: `frontend/src/api/http.ts:36-39`
- Modify: `backend/src/main/java/com/yantu/security/JwtAuthenticationFilter.java:24-37`（同步后端）

**问题：** 401 后用 `location.href` 硬跳登录页，丢所有未保存的草稿（错题编辑、计划表单）。且后端 JWT 解析失败抛 500 而非 401。

**变更：**
1. **后端** `JwtAuthenticationFilter` 包 `try/catch (JwtException ex)`，返 401 + 中文 message。
2. **后端** 配合 Task 14 把 `JwtException` 映射到 401。
3. **前端** 401 时：
   - `ElMessage.warning('登录已过期，请重新登录')`
   - `auth.clear()`
   - `router.push({ path: '/login', query: { redirect: router.currentRoute.value.fullPath } })`（不要 hard reload）
4. **前端** 登录页 `onMounted` 检查 `route.query.redirect`，登录成功后 `router.push(redirect || '/dashboard')`。
5. **前端** axios 响应拦截器增加 422 静默分支（让 `el-form` 红字生效，不再 ElMessage 重复）。

**验证：**
- token 过期后做任意请求 → 软跳登录 + toast + 草稿保留（错题编辑场景）。
- 后端手动构造过期 token → 401 + 中文 message。

- [ ] 后端 filter catch
- [ ] 前端 401 软跳
- [ ] 登录页 redirect
- [ ] 422 静默
- [ ] 手动验证

---

## Task 16: 错误信息透出后端 message

**Files:**
- Modify: 所有列表页的 catch 块（6 个 view）

**问题：** 多个 catch 写死 `'加载失败' / '操作失败'`，不读 `err.response.data.message`，用户看不到具体原因。

**变更：**
抽全局工具 `utils/error.ts`：
```ts
export function extractErrorMessage(err: unknown, fallback: string): string {
  return (err as any)?.response?.data?.message || fallback
}
```
所有 catch 改用：`ElMessage.error(extractErrorMessage(err, '加载失败'))`。

**验证：**
- 触发 409 "今天已经打卡" → toast 显示"今天已经打卡"而非"操作失败"。

- [ ] `utils/error.ts` 工具
- [ ] 6 个 view 替换
- [ ] 手动验证

---

## Task 17: 列表页 loading / 空态 / 防双击

**Files:**
- Modify: 6 个列表页 + 详情页 dialog

**问题：** 列表页普遍缺：
- loading 态（数据加载中显示骨架或 spinner）
- 空态（`<el-table :data="list" empty-text="还没有计划，去新建一个吧">`）
- 防双击（删除、下载、状态变更时按钮 disabled + loading）

**变更：**
1. 每个列表页加 `loading = ref(false)`，包住 `load()`。
2. el-table 加 `empty-text`。
3. 行级操作按钮：维护 `busyIds: Set<number>`，按钮 `:loading="busyIds.has(row.id)" :disabled="..."`。
4. dialog 关闭时 `formRef.value?.clearValidate()` 重置红字。

**验证：**
- 新用户 0 条数据时列表显示空态文案。
- 删除按钮连点 3 次只触发 1 次接口。
- 错题/计划 dialog 重开时无残留红字。

- [ ] 6 个列表页 loading
- [ ] 6 个列表页空态
- [ ] 6 个列表页防双击
- [ ] dialog clearValidate
- [ ] 手动验证

---

## Task 18: 番茄钟容差 / 计划暂停 / 错题删图 / 24h 取消提示

**Files:**
- Modify: `backend/src/main/java/com/yantu/study/service/StudyService.java:73`
- Modify: `frontend/src/views/plan/PlanListView.vue:39-45`
- Modify: `frontend/src/views/wrong/WrongQuestionView.vue:79-87`
- Modify: `frontend/src/composables/usePomodoro.ts`
- Modify: `frontend/src/views/study/CheckinView.vue`

**问题：**
- 番茄钟可提前 5 秒完成（容差写死）
- 学习计划无"暂停"按钮（后端支持 PAUSED，前端没暴露）
- 错题编辑无法删图，只能替换
- 24h 自动取消番茄钟前端无任何提示

**变更：**
1. 番茄钟容差：把 `- 5` 改为 `0`（严格到点）或做成可配置（`yantu.timer.tolerance-seconds: 5`）。
2. 计划列表加"暂停/恢复"按钮（`ACTIVE ↔ PAUSED`），状态机校验由后端 `PlanService.updateStatus` 拒绝非法转换。
3. 错题编辑表单加"移除图片"checkbox → DTO 加 `removeImage: boolean` → service 把旧图删了。
4. 番茄钟 24h 取消：后端 `autoCancelStale` 返回"被取消的列表"，前端 usePomodoro 在 `loadRunning` 时检测并 `ElMessage.info('您有一段未完成的番茄钟已自动取消')`。

**验证：**
- 计划 ACTIVE → 点暂停 → 状态变 PAUSED → 列表不计入完成率统计。
- 错题带图 → 勾"移除图片"保存 → 图被清且磁盘文件被删。
- 24h 前 RUNNING 记录 → 调 `loadRunning` → 弹 info 提示。

- [ ] 番茄钟容差修正
- [ ] 计划暂停按钮
- [ ] 错题删图
- [ ] 24h 取消提示
- [ ] 手动验证 4 类

---

# 不在本计划内（明示避免）

- **JWT refresh token**（影响所有路径，独立项目）
- **Spring Security RBAC**（当前 hasRole 已够用）
- **MFA / 短信验证**
- **CDN / 对象存储替换本地 upload**
- **i18n**（目前全中文硬编码）
- **E2E 测试框架**（Playwright/Cypress）
- **CI / 自动化部署**（目前是手动 mvn + jar）
- **性能压测 / APM**

---

# 验证总则

每完成一档（P0/P1/P2/P3）后必须跑：

```bash
# 后端
mvn -f backend/pom.xml test           # 必须 ≥ 27 通过且不增 0
mvn -f backend/pom.xml package -DskipTests

# 前端
cd frontend
npm run build                         # vue-tsc + vite 必须通过
```

手测清单（每档抽 1 个真实用户流）：
- P0: 新建计划 → 看 `/statistics` 完成率真实数字
- P1: 错题上传/编辑/删除 → `uploads/wrong-images/` 干净
- P2: 跨时区环境跑番茄钟 1 分钟 → 倒计时准
- P3: token 过期场景 → 软跳登录 + 草稿保留

---

# 执行节奏建议

| 周 | 完成 | 备注 |
|---|---|---|
| Week 1 (Day 1–2) | P0 全部 3 任务 | 必须先做，避免数据持续脏 |
| Week 1 (Day 3–5) | P1 全部 5 任务 | 并发安全收尾 |
| Week 2 | P2 全部 5 任务 | 契约对齐 + 通用模式 |
| Week 3+ | P3 全部 5 任务 | 体验打磨，可与新功能并行 |

每完成一个 Task 走一次 `mvn test` + `npm run build`，每完成一档跑一次手测。
