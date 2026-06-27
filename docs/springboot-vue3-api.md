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
- `PATCH /api/plans/{id}/status`
- `GET /api/study-records/running`
- `POST /api/study-records/timer/start`
- `POST /api/study-records/timer/complete`
- `POST /api/study-records/timer/cancel`
- `POST /api/study-records/manual`
- `POST /api/checkins`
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
- `GET /api/admin/dashboard`
- `PATCH /api/admin/users/{id}/status`
- `PATCH /api/admin/resources/{id}/status`

> 上述清单反映后端已落地接口。前端 Vue 3 工程（`frontend/`）按此契约对接，未实现的
> 后端接口前端会以约定的请求/响应结构先行编码，待后端补齐后自动连通。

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
  "musicId": "rain",
  "musicEnabled": true,
  "defaultPomodoroMinutes": 45,
  "theme": "night"
}
```

校验规则：`subjects` 至少 1 项；单个科目最长 30；`defaultSubject` 必须在 `subjects`
中；`musicId` 为 `none/rain/lofi/library`；`theme` 为 `ink/night/grid/sakura`；
`defaultPomodoroMinutes` 为 1-180。
