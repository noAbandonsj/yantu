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
- `GET /api/statistics/overview`
- `GET /api/statistics/daily`
- `GET /api/statistics/subjects`
- `GET /api/statistics/checkins`
- `GET /api/statistics/plans`
- `GET /api/settings`
- `PUT /api/settings`
- `GET /api/ai/conversations`
- `POST /api/ai/conversations`
- `GET /api/ai/conversations/{id}/messages`
- `POST /api/ai/conversations/{id}/messages`
- `POST /api/ai/plan-drafts/save`
- `POST /api/ai/wrong-question-drafts/save`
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
  "theme": "ink",
  "aiWrongQuestionSaveMode": "DRAFT_CONFIRM"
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
  "theme": "night",
  "aiWrongQuestionSaveMode": "DRAFT_CONFIRM"
}
```

校验规则：`subjects` 至少 1 项；单个科目最长 30；`defaultSubject` 必须在 `subjects`
中；`musicId` 为 `none/piano_spirited_away`；`theme` 为 `ink/night/grid/sakura`；
`defaultPomodoroMinutes` 为 1-180；`aiWrongQuestionSaveMode` 为 `DRAFT_CONFIRM/AUTO_SAVE`。

## AI 助手

AI 助手由管理员统一配置模型服务，学生和管理员共用同一个对话入口。所有会话和消息都按当前 JWT 用户隔离。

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

### GET /api/ai/conversations/{id}/messages

读取当前登录用户某个 AI 会话的消息列表。只能读取自己的会话。

响应 `data[]`：

```json
{
  "id": 10,
  "role": "ASSISTANT",
  "content": "已整理为计划草稿。",
  "attachmentType": null,
  "attachmentPath": null,
  "structuredType": "PLAN_DRAFT",
  "structuredPayload": "{\"type\":\"PLAN_DRAFT\",\"plans\":[]}",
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

响应 `data`：

```json
{
  "assistantMessage": {
    "id": 11,
    "role": "ASSISTANT",
    "content": "已生成错题草稿。",
    "structuredType": "WRONG_QUESTION_DRAFT",
    "structuredPayload": "{\"type\":\"WRONG_QUESTION_DRAFT\"}",
    "createdAt": "2026-06-28T10:06:00"
  },
  "structuredCards": [
    {
      "type": "WRONG_QUESTION_DRAFT",
      "payload": {},
      "missingFields": []
    }
  ],
  "autoSavedResults": []
}
```

当 AI 未启用或配置不完整时返回 400，错误消息分别为 `AI暂不可用` 或 `AI配置不完整`。

### POST /api/ai/plan-drafts/save

将 AI 生成并由用户确认/编辑后的计划草稿保存为学习计划。

请求体：

```json
{
  "conversationId": 1,
  "assistantMessageId": 11,
  "plans": [
    {
      "title": "数学强化",
      "subject": "数学",
      "dailyTargetMinutes": 90,
      "remark": "高数与线代交替"
    }
  ]
}
```

响应为保存后的 `PlanResponse[]`。后端会校验 `conversationId` 和 `assistantMessageId` 属于当前用户。

### POST /api/ai/wrong-question-drafts/save

将 AI 生成并由用户确认/编辑后的错题草稿保存为错题。

请求体：

```json
{
  "conversationId": 1,
  "assistantMessageId": 11,
  "subject": "数学",
  "title": "极限题",
  "content": "题目内容",
  "answer": "参考答案",
  "analysis": "解析",
  "difficulty": "MEDIUM"
}
```

响应为保存后的 `WrongQuestionResponse`。如果同一会话中存在用户上传图片，保存错题时会复用该图片路径。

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
