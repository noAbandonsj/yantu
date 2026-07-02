# Spring Boot 后端 API

Base URL: `/api`

认证方式：

```http
Authorization: Bearer <accessToken>
```

统一响应：

```json
{
  "code": 200,
  "message": "success",
  "data": {},
  "traceId": null
}
```

当前后端已实现接口范围：

- `POST /api/auth/register`
- `POST /api/auth/login`
- `GET /api/users/me`
- `PUT /api/users/me`
- `PUT /api/users/password`
- `GET /api/plans`
- `POST /api/plans`
- `PUT /api/plans/{id}`
- `DELETE /api/plans/{id}`
- `GET /api/study-records/running`
- `POST /api/study-records/timer/start`
- `POST /api/study-records/timer/complete`
- `POST /api/study-records/timer/cancel`
- `POST /api/study-records/timer/pause`
- `POST /api/study-records/timer/resume`
- `POST /api/study-records/manual`
- `POST /api/checkins`
- `PUT /api/checkins/{id}/remark`
- `GET /api/checkins/recent`
- `GET /api/wrong-questions`
- `POST /api/wrong-questions`
- `PUT /api/wrong-questions/{id}`
- `DELETE /api/wrong-questions/{id}`
- `PATCH /api/wrong-questions/{id}/mastery`
- `GET /api/resources`
- `GET /api/resources/mine`
- `POST /api/resources`
- `GET /api/resources/{id}/download`
- `DELETE /api/resources/{id}`
- `GET /api/private-resources`
- `POST /api/private-resources`
- `GET /api/private-resources/{id}/download`
- `DELETE /api/private-resources/{id}`
- `POST /api/private-resources/{id}/publish-requests`

资料模块边界：`/api/private-resources` 是“我的资料”私有库；`/api/resources` 是公共资料中心，前端公共页只展示和下载审核通过的资料。用户申请公开时通过私有资料接口复制生成 `resource(PENDING)` 审核记录。

- `GET /api/statistics/overview`
- `GET /api/statistics/daily`
- `GET /api/statistics/subjects`
- `GET /api/statistics/checkins`
- `GET /api/statistics/plans`
- `GET /api/settings`
- `PUT /api/settings`
- `GET /api/ai/conversations`
- `POST /api/ai/conversations`
- `DELETE /api/ai/conversations/{id}`
- `GET /api/ai/conversations/{id}/messages`
- `POST /api/ai/conversations/{id}/messages`
- `GET /api/admin/dashboard`
- `PATCH /api/admin/users/{id}/status`
- `PATCH /api/admin/resources/{id}/status`
- `GET /api/admin/ai-config`
- `PUT /api/admin/ai-config`
- `POST /api/admin/ai-config/test`

> 上述清单反映后端已落地接口。前端 Vue 3 工程（`frontend/`）按此契约对接，未实现的
> 后端接口前端会以约定的请求/响应结构先行编码，待后端补齐后自动连通。

## 学习计划

### GET /api/plans

读取当前登录用户的学习计划分页列表。计划响应会包含从 `study_record` 聚合出的累计完成分钟数、今日完成分钟数和今日进度百分比，不在 `study_plan` 表中冗余存储。
计划的页面状态由后端按今日学习记录自动计算，不提供手动完成、暂停或恢复接口。

响应 `records[]`：

```json
{
  "id": 1,
  "title": "数学强化",
  "subject": "数学",
  "dailyTargetMinutes": 60,
  "status": "ACTIVE",
  "todayStatus": "COMPLETED",
  "remark": "高数复盘",
  "completedMinutes": 1800,
  "todayCompletedMinutes": 45,
  "progressPercent": 75,
  "streakDays": 3
}
```

`completedMinutes` 只统计该计划下 `status='COMPLETED'` 的累计学习记录；`todayCompletedMinutes`
只统计今天该计划下 `status='COMPLETED'` 的学习记录；`progressPercent` 按“今日完成分钟数 /
每日目标分钟数”计算，最大为 100。`todayStatus` 由后端按今天该计划 `COMPLETED`
学习记录自动计算，取值为 `IN_PROGRESS` / `COMPLETED`。`streakDays` 从最近应完成日
向前统计连续达标天数；若今天未达标，则从昨天开始统计，避免当天尚未学习时清零历史连续记录。
学习计划接口不再要求或返回开始日期、目标日期。

### POST /api/plans

创建学习计划。后端从 JWT 获取当前用户，计划默认状态为 `ACTIVE`。

请求体：

```json
{
  "title": "数学强化",
  "subject": "数学",
  "dailyTargetMinutes": 60,
  "remark": "高数复盘"
}
```

### PUT /api/plans/{id}

更新当前登录用户自己的学习计划。请求体同 `POST /api/plans`。

## 番茄钟与学习记录

### POST /api/study-records/timer/start

启动番茄钟。`planId` 可为空；如果传入，后端会校验计划属于当前登录用户且状态为 `ACTIVE`，并使用该计划的科目写入学习记录。

请求体：

```json
{
  "planId": 1,
  "subject": "数学",
  "plannedMinutes": 25
}
```

`plannedMinutes` 范围为 1-180；同一用户已有运行中的番茄钟时返回 409。

计时相关接口（`running/start/pause/resume/complete/cancel`）返回 `StudyRecordResponse`：

```json
{
  "id": 1,
  "planId": 1,
  "subject": "数学",
  "plannedMinutes": 25,
  "startTime": "2026-07-02T10:00:00",
  "endTime": null,
  "durationMinutes": null,
  "pausedAt": null,
  "pausedSeconds": 0,
  "serverTime": "2026-07-02T10:12:00",
  "status": "RUNNING"
}
```

`pausedAt` 非空表示当前番茄钟处于暂停状态；`pausedSeconds` 为历史暂停累计秒数，不包含当前暂停段。

### POST /api/study-records/timer/pause

暂停当前登录用户自己的运行中番茄钟。重复暂停同一条记录会返回当前暂停状态。

请求体：

```json
{
  "recordId": 1
}
```

### POST /api/study-records/timer/resume

继续当前登录用户自己的暂停中番茄钟。后端会把本次暂停时长累计到 `pausedSeconds` 并清空 `pausedAt`。

请求体：

```json
{
  "recordId": 1
}
```

处于暂停状态的番茄钟不能直接完成，需先调用继续接口。

## 每日打卡

### POST /api/checkins

按服务器日期创建当前登录用户的今日打卡。每天只能打卡一次。

请求体：

```json
{
  "remark": "今天完成英语阅读复盘"
}
```

`remark` 可为空，最长 200 字。重复打卡返回 409。

### PUT /api/checkins/{id}/remark

更新当前登录用户某条打卡记录的备注。只能更新自己的打卡记录。

请求体：

```json
{
  "remark": "补充今日复盘"
}
```

`remark` 可为空，最长 200 字；记录不存在或不属于当前用户返回 404。

## 错题本

### GET /api/wrong-questions

读取当前登录用户的错题分页列表。支持按科目、掌握度和关键词筛选，默认按创建时间倒序。

响应 `records[]`：

```json
{
  "id": 1,
  "subject": "数学",
  "title": "极限题",
  "content": "题目内容",
  "answer": "参考答案",
  "analysis": "解析",
  "imageUrl": "wrong-images/2026/06/example.png",
  "masteryStatus": "UNREVIEWED",
  "difficulty": "MEDIUM",
  "createdAt": "2026-06-28T09:00:00"
}
```

### POST /api/wrong-questions

创建错题。请求类型为 `multipart/form-data`，表单字段包含 `subject`、`title`、`content`、`answer`、
`analysis`、`difficulty`，可选文件字段为 `image`。后端从 JWT 获取当前用户；创建成功响应会返回
非空 `createdAt`。

### PUT /api/wrong-questions/{id}

更新当前登录用户自己的错题。请求字段同创建接口；如果上传新 `image`，会替换原图片。

### PATCH /api/wrong-questions/{id}/mastery

更新掌握度。

请求体：

```json
{
  "masteryStatus": "REVIEWING"
}
```

## 我的私有资料

`/api/private-resources` 是个人私有资料库接口；上传后默认只对当前登录用户可见，不进入公共资料中心审核流。
公共发布通过 `POST /api/private-resources/{id}/publish-requests` 复制文件并创建公共 `resource(PENDING)`。

### GET /api/private-resources

分页读取当前登录用户的私有资料。支持 `keyword`、`category`、`publishStatus` 筛选。

`publishStatus` 取值：`UNPUBLISHED` / `PENDING` / `APPROVED` / `REJECTED` / `OFFLINE`。

响应 `records[]`：

```json
{
  "id": 1,
  "title": "数学错题整理",
  "category": "数学",
  "description": "个人复盘资料",
  "originalName": "math.pdf",
  "fileSize": 1024,
  "fileType": "pdf",
  "publishStatus": "UNPUBLISHED",
  "rejectReason": null,
  "createdAt": "2026-07-02T10:00:00"
}
```

### POST /api/private-resources

上传当前登录用户的私有资料。请求类型为 `multipart/form-data`，字段包含 `title`、`category`、`description` 和 `file`。
文件扩展名仅支持 `pdf` / `doc` / `docx` / `ppt` / `pptx` / `xls` / `xlsx` / `zip` / `md` / `txt`。

### GET /api/private-resources/{id}/download

下载当前登录用户自己的私有资料。非本人资料返回 404。

### DELETE /api/private-resources/{id}

删除当前登录用户自己的私有资料，并 best-effort 清理私有文件。删除私有资料不影响已经复制出去的公共资料。

### POST /api/private-resources/{id}/publish-requests

从私有资料申请发布到公共资料中心。后端复制文件并创建一条 `PENDING` 公共资料记录。

请求体：

```json
{
  "title": "数学错题整理",
  "category": "数学",
  "description": "适合强化阶段复盘使用"
}
```

当该私有资料最新公共副本为 `PENDING` 或 `APPROVED` 时返回 409；`REJECTED` 或 `OFFLINE` 后可重新申请。

## 系统设置

### GET /api/settings

读取当前登录用户的系统设置。若用户还没有保存过设置，后端返回默认设置。

响应 `data`：

```json
{
  "subjects": ["数学", "英语", "政治", "专业课"],
  "defaultSubject": "数学",
  "musicId": "none",
  "musicEnabled": false,
  "defaultPomodoroMinutes": 25,
  "theme": "ink"
}
```

### PUT /api/settings

整体保存当前登录用户的系统设置。用户身份从 JWT 获取，前端不传 `userId`。

请求体：

```json
{
  "subjects": ["数学", "英语", "政治", "专业课"],
  "defaultSubject": "数学",
  "musicId": "piano_spirited_away",
  "musicEnabled": true,
  "defaultPomodoroMinutes": 45,
  "theme": "night"
}
```

校验规则：`subjects` 至少 1 项；单个科目最长 30；`defaultSubject` 必须在 `subjects`
中；`musicId` 为 `none/piano_spirited_away`；`theme` 为 `ink/night/grid/sakura`；
`defaultPomodoroMinutes` 为 1-180。

## AI 助手

AI 助手由管理员统一配置模型服务，学生和管理员共用同一个对话入口。所有会话和消息都按当前 JWT 用户隔离。
AI 使用 Spring AI `@Tool` 执行学习计划和错题创建工具，工具执行时由后端绑定当前 JWT 用户，前端不传 `userId`。

### GET /api/ai/conversations

读取当前登录用户的 AI 会话列表，按最近更新时间倒序。

响应 `data[]`：

```json
{
  "id": 1,
  "title": "新的 AI 会话",
  "createdAt": "2026-06-28T10:00:00",
  "updatedAt": "2026-06-28T10:05:00"
}
```

### POST /api/ai/conversations

创建当前登录用户的 AI 会话。

请求体：

```json
{
  "title": "数学计划"
}
```

`title` 可为空，后端使用默认标题。

### DELETE /api/ai/conversations/{id}

删除当前登录用户自己的 AI 会话。删除会话会同步清空该会话下的全部消息；只能删除自己的会话。

响应 `data`：

```json
null
```

### GET /api/ai/conversations/{id}/messages

读取当前登录用户某个 AI 会话的消息列表。只能读取自己的会话。

响应 `data[]`：

```json
{
  "id": 10,
  "role": "ASSISTANT",
  "content": "已创建学习计划。",
  "attachmentType": null,
  "attachmentPath": null,
  "createdAt": "2026-06-28T10:05:00"
}
```

### POST /api/ai/conversations/{id}/messages

向 AI 会话发送消息。请求类型为 `multipart/form-data`。

表单字段：

| 字段 | 类型 | 必填 | 说明 |
|---|---|---|---|
| content | string | 否 | 用户文字，最长 1000 |
| image | file | 否 | 题目图片，仅 `jpg/jpeg/png/webp` |

`content` 和 `image` 至少提供一个。图片大小不能超过管理员 AI 配置中的 `maxImageSizeMb`。
`jpg/jpeg/png` 图片宽高必须均大于 10 像素；`webp` 仍按扩展名和大小校验，具体可用性由模型服务返回。

响应 `data`：

```json
{
  "assistantMessage": {
    "id": 11,
    "role": "ASSISTANT",
    "content": "已为你创建错题记录。",
    "createdAt": "2026-06-28T10:06:00"
  },
  "toolResults": [
    {
      "id": 12,
      "subject": "数学",
      "title": "极限题"
    }
  ]
}
```

当 AI 未启用或配置不完整时返回 400，错误消息分别为 `AI暂不可用` 或 `AI配置不完整`。

## 管理后台 AI 配置

以下接口仅管理员可访问。AI 配置为全站唯一配置，API Key 仅加密保存，读取时只返回掩码。

### GET /api/admin/ai-config

读取当前全站 AI 配置。

响应 `data`：

```json
{
  "enabled": true,
  "provider": "OPENAI_COMPATIBLE",
  "baseUrl": "https://api.openai.com/v1",
  "apiKeyMask": "sk-****abcd",
  "textModel": "gpt-4.1-mini",
  "visionModel": "gpt-4.1-mini",
  "timeoutSeconds": 60,
  "maxImageSizeMb": 5
}
```

### PUT /api/admin/ai-config

保存全站 AI 配置。`apiKey` 留空时保留已保存密钥。

请求体：

```json
{
  "enabled": true,
  "provider": "OPENAI_COMPATIBLE",
  "baseUrl": "https://api.openai.com/v1",
  "apiKey": "sk-...",
  "textModel": "gpt-4.1-mini",
  "visionModel": "gpt-4.1-mini",
  "timeoutSeconds": 60,
  "maxImageSizeMb": 5
}
```

校验规则：`provider` 仅支持 `OPENAI_COMPATIBLE`；启用时 `baseUrl`、API Key 或已有密钥、`textModel`、
`visionModel` 必须完整；`timeoutSeconds` 范围 5-180；`maxImageSizeMb` 范围 1-20。

### POST /api/admin/ai-config/test

使用当前已保存且启用的 AI 配置进行一次连通性测试。

响应 `data`：

```json
true
```
