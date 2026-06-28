# 学习计划每日自动状态设计

日期：2026-06-28

## 背景

当前学习计划更像“每日循环任务”：计划只包含标题、科目、每日目标分钟数和备注，不再向页面或 API 暴露开始日期、目标日期或总目标。现有页面提供“完成”按钮，会把计划持久化状态改为 `COMPLETED`，这和每日任务模型冲突：今天完成不代表整个计划永久结束。

本次调整把计划状态改为后端实时计算，不再由用户手动管理。

## 目标

- 学习计划列表按当天完成情况自动显示“今日进行中”或“今日已完成”。
- 移除手动“完成”、暂停和恢复行为。
- 保留编辑和删除；删除继续使用现有二次确认。
- 增加“连续达标天数”，帮助用户看到习惯坚持情况。
- 不改变 Spring Boot + Vue 3 技术路线，不引入新依赖。

## 非目标

- 不做计划总目标、目标日期、长期完成率。
- 不新增暂停/恢复。
- 不新增软删除或回收站。
- 不删除历史学习记录。

## 后端设计

`study_plan.status` 作为兼容旧表结构的内部字段保留，但学习计划页面不再把它作为用户可操作状态。新建计划仍写入 `ACTIVE`。`PlanResponse.status` 暂时保留以降低接口破坏面，但前端计划页不再使用它；状态筛选参数也从计划页移除。

`GET /api/plans` 的 `PlanResponse` 增加两个计算字段：

- `todayStatus`：`IN_PROGRESS` 或 `COMPLETED`
- `streakDays`：当前连续达标天数

计算规则：

- 只统计该计划下 `study_record.status = 'COMPLETED'` 的学习记录。
- `todayCompletedMinutes >= dailyTargetMinutes` 时，`todayStatus = 'COMPLETED'`；否则为 `IN_PROGRESS`。
- `streakDays` 从“最近应完成日”向前连续计算：
  - 如果今天已达标，从今天开始倒推。
  - 如果今天未达标，从昨天开始倒推，避免用户上午尚未学习时把昨天以前的连续记录立刻清零。
  - 任意一天未达到 `dailyTargetMinutes` 即停止。

删除 `PATCH /api/plans/{id}/status` 后端接口，并从 API 文档中移除，避免外部调用继续手动改状态。

删除计划沿用当前行为：前端二次确认后调用 `DELETE /api/plans/{id}`。数据库外键 `study_record.plan_id ON DELETE SET NULL` 会保留历史学习记录，但删除后这些记录不再归属该计划。

## 前端设计

学习计划页面调整为每日任务视图：

- 移除状态筛选。
- 状态列显示 `todayStatus`：
  - `IN_PROGRESS`：今日进行中
  - `COMPLETED`：今日已完成
- 新增“连续达标”列，展示 `streakDays` 天。
- 操作列只保留“编辑 / 删除”。
- 删除仍弹出确认框，说明删除后历史学习记录保留但会与该计划解除关联。

页面已有跨日自动刷新逻辑，本次沿用：日期变化后重新拉取列表，今日状态会自动回到新一天的计算结果。

## 数据流

```text
Vue PlanListView
  -> GET /api/plans
  -> PlanService.list()
  -> study_plan + study_record(COMPLETED) 聚合
  -> PlanResponse(todayStatus, streakDays, todayCompletedMinutes, progressPercent)
  -> 页面展示今日状态、今日进度、连续达标天数
```

## 错误处理

- 创建、编辑、删除计划仍沿用当前业务异常处理。
- 删除计划仍使用现有二次确认；用户取消确认时不发请求。
- 计划不存在或不属于当前用户仍返回 404。

## 测试

后端补充 `PlanServiceTest`：

- 今日完成分钟数达到目标时，`todayStatus = COMPLETED`。
- 今日未达标但昨天和前天达标时，`streakDays = 2`。
- 今日达标且昨天达标时，`streakDays` 包含今天。

前端执行 `npm run build`，确认字段和页面模板类型正确。

后端执行 `mvn test`，确认计划服务和既有用例全绿。
