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
- `GET /api/admin/dashboard`
- `PATCH /api/admin/users/{id}/status`
- `PATCH /api/admin/resources/{id}/status`

前端 Vue 3 工程本轮尚未实现。
