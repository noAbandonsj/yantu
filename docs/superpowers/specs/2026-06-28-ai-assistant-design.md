# AI 助手设计

## 背景

研途助手当前已经具备学习计划、番茄钟、每日打卡、错题本、资料中心、学习统计、系统设置和管理后台。AI 第一版不做分散入口，也不在计划页或错题页额外增加快捷按钮，而是在学生端和管理员端提供同一个统一的“AI 助手”入口。

AI 助手是一个面向学习场景的对话式智能体。学生和管理员都能使用相同能力；管理员额外拥有管理后台里的 AI 服务配置入口。第一版聚焦两个强业务任务：自然语言创建学习计划、上传题目图片识别并生成错题。

## 目标

- 引入 Spring AI，为后续对话、图片识别、资料总结和学习复盘扩展打基础。
- 新增统一 AI 助手页面，学生端和管理员端都可以进入。
- 通过自然语言生成现有学习计划结构的草案，并附带 AI 建议说明。
- 通过图片识别生成错题草稿，默认由用户确认后保存。
- 持久化 AI 对话历史，用户再次进入时可以查看历史会话和消息。
- 管理员在管理后台统一配置全站 AI 服务，普通用户不接触 API Key。

## 非目标

- 不做多个 AI 功能入口或独立功能页。
- 不让 AI 第一版直接执行管理员后台操作。
- 不做复杂 RAG、资料向量检索或长期记忆。
- 不让前端直接调用大模型接口。
- 不把 API Key 存在前端或返回给普通用户。
- 不改变现有学习计划和错题保存的权限边界。

## 用户体验

### 统一入口

学生端导航新增“AI 助手”。管理员端导航也新增“AI 助手”，两者进入同一个页面或同一套复用组件。

AI 助手页面采用单一对话界面：

- 用户输入自然语言问题或学习目标。
- 用户可以随消息上传一张题目图片。
- AI 返回普通文本答复。
- 当 AI 生成学习计划或错题时，答复下方附带结构化确认卡片。
- 用户可以编辑卡片字段，然后确认保存或取消。

页面不展示“创建计划”“识别错题”两个固定标签。智能体根据用户消息和附件判断意图。

### 创建学习计划

用户可以输入：

```text
帮我制定 60 天考研数学复习计划，每天 2 小时，重点是高数和线代。
```

AI 返回：

- 一段学习安排建议。
- 若干条计划草案，每条包含现有计划字段：
  - 标题
  - 科目
  - 每日目标分钟数
  - 备注

前端展示可编辑计划草案卡片。用户确认后，前端调用保存接口，后端复用 `PlanService` 创建计划。计划仍是当前系统的每日循环目标，不引入多日任务表。

### 图片识别生成错题

用户上传题目图片并可补充说明：

```text
识别这道题，帮我加入错题本。
```

AI 返回错题草稿：

- 科目
- 标题
- 题干内容
- 参考答案
- 解析
- 难度

默认保存模式是 `DRAFT_CONFIRM`：只生成草稿，用户确认后保存。

用户可在个人系统设置里把错题保存模式改为 `AUTO_SAVE`。自动保存模式下，识别结果满足最低字段要求时后端自动创建错题，并在对话里展示已保存结果；字段不完整时仍退回草稿确认。

## 权限与角色

学生和管理员使用同一个 AI 助手能力集。管理员第一版不拥有额外 AI 后台操作工具。

管理员额外拥有“管理后台 / AI 配置”页面，用于配置全站 AI 服务。普通用户不能读取、修改或看到 AI 服务配置。

所有 AI 相关本人数据都必须从 JWT 当前用户获取 `userId`：

- 会话归属当前用户。
- 消息归属当前用户的会话。
- 保存计划只能保存到当前用户。
- 保存错题只能保存到当前用户。

## 管理员 AI 配置

管理后台新增“AI 配置”页面。

配置项：

- 是否启用 AI。
- 供应商：第一版支持 OpenAI 兼容接口，后续可扩展 Ollama 或其它供应商。
- Base URL。
- API Key。
- 文本模型。
- 视觉模型。
- 超时时间秒数。
- 最大图片大小 MB。

API Key 保存后，前端查询配置时只返回脱敏值，例如 `sk-****abcd`。后端数据库必须加密保存 API Key，密钥通过后端环境变量提供；未配置加密密钥时禁止保存非空 API Key。API Key 不写入日志、不返回明文、不进入前端状态。

配置来自数据库。后端调用 AI 时读取当前启用配置，并用 Spring AI 构建对应客户端。管理员修改配置后不需要重启后端即可生效。

## 普通用户设置

现有 `system_setting` 增加用户级 AI 偏好：

```text
ai_wrong_question_save_mode
```

取值：

- `DRAFT_CONFIRM`：生成草稿，确认后保存。默认值。
- `AUTO_SAVE`：识别成功后自动保存；字段不完整时仍转草稿确认。

该设置只影响当前用户的错题识别保存行为，不影响 AI 服务配置。

## 数据模型

### ai_config

保存全站 AI 服务配置。第一版可以只允许一条 active 配置。

核心字段：

- `id`
- `enabled`
- `provider`
- `base_url`
- `api_key_cipher`
- `api_key_mask`
- `text_model`
- `vision_model`
- `timeout_seconds`
- `max_image_size_mb`
- `created_at`
- `updated_at`
- `updated_by`

### ai_conversation

保存用户会话。

核心字段：

- `id`
- `user_id`
- `title`
- `created_at`
- `updated_at`

索引：

- `user_id, updated_at`

### ai_message

保存会话消息。

核心字段：

- `id`
- `conversation_id`
- `user_id`
- `role`：`USER` / `ASSISTANT` / `SYSTEM`
- `content`
- `attachment_type`
- `attachment_path`
- `structured_type`：`NONE` / `PLAN_DRAFT` / `WRONG_QUESTION_DRAFT`
- `structured_payload`
- `created_at`

`structured_payload` 用 JSON 保存 AI 返回的计划草案或错题草稿。图片附件按后端上传文件规范保存相对路径，不能保存任意客户端路径。AI 识别错题时，原始题目图片随会话消息保存；用户确认保存错题时，默认把该图片作为错题图片写入 `wrong_question.image_url`。

### system_setting

新增：

- `ai_wrong_question_save_mode`

默认 `DRAFT_CONFIRM`。

### wrong_question

新增：

- `source`

取值：

- `MANUAL`
- `AI`

现有手工创建错题默认 `MANUAL`。AI 保存错题时写入 `AI`。

## 后端架构

新增 `com.yantu.ai` 模块：

```text
com.yantu.ai
├─ controller
│  ├─ AiAssistantController
│  └─ AdminAiConfigController
├─ service
│  ├─ AiAssistantService
│  ├─ AiConfigService
│  ├─ AiConversationService
│  ├─ AiPlanDraftService
│  └─ AiWrongQuestionDraftService
├─ entity
├─ mapper
├─ dto
└─ vo
```

### Spring AI

后端引入 Spring AI OpenAI starter：

```xml
<dependency>
  <groupId>org.springframework.ai</groupId>
  <artifactId>spring-ai-starter-model-openai</artifactId>
</dependency>
```

第一版以 OpenAI 兼容接口作为主路径。由于配置来自数据库，AI 服务层不依赖固定的 `application.yml` API Key。`application.yml` 只保留非敏感默认值或开关兜底；实际供应商、Base URL、API Key 和模型名由管理员配置读取。

### 智能体编排

`AiAssistantService` 负责一次对话请求的业务编排：

1. 校验 AI 是否已启用并完成配置。
2. 校验当前用户和会话归属。
3. 保存用户消息和附件。
4. 构造系统提示词、会话上下文和用户输入。
5. 调用 Spring AI 获取回复。
6. 解析结构化结果。
7. 保存 AI 消息。
8. 根据用户设置决定是否自动保存错题。
9. 返回文本回复、结构化卡片和会话信息。

计划和错题保存不由 AI 直接写表：

- 保存计划复用 `PlanService`。
- 保存错题复用 `WrongQuestionService`。

这样可以继续沿用本人数据、校验、事务和异常处理规则。

## API 设计

### 学生/管理员通用 AI 助手

`GET /api/ai/conversations`

读取当前用户会话列表。

`POST /api/ai/conversations`

创建新会话。

`GET /api/ai/conversations/{id}/messages`

读取当前用户某个会话的消息。

`POST /api/ai/conversations/{id}/messages`

发送消息，可带一张图片附件。请求使用 `multipart/form-data`：

- `content`
- `image` 可选

响应包含：

- `assistantMessage`
- `structuredCards`
- `autoSavedResults`

`POST /api/ai/plan-drafts/save`

保存 AI 生成的计划草案。请求体包含 `conversationId`、`assistantMessageId` 和用户编辑后的计划字段。后端校验该 AI 消息属于当前用户，再按当前用户创建计划。

`POST /api/ai/wrong-question-drafts/save`

保存 AI 生成的错题草稿。请求体包含 `conversationId`、`assistantMessageId` 和用户编辑后的错题字段。后端校验该 AI 消息属于当前用户，再按当前用户创建错题；如果对应 AI 消息包含图片附件，则复用该图片作为错题图片。

### 管理员 AI 配置

`GET /api/admin/ai-config`

读取 AI 配置。API Key 只返回脱敏值。

`PUT /api/admin/ai-config`

保存 AI 配置。

`POST /api/admin/ai-config/test`

测试当前配置是否可用。只返回成功或失败原因，不返回模型原始敏感信息。

## 前端架构

新增：

```text
frontend/src/api/ai.ts
frontend/src/views/ai/AiAssistantView.vue
frontend/src/views/admin/AdminAiConfigView.vue
```

导航：

- 学生侧主导航新增“AI 助手”。
- 管理侧导航新增“AI 助手”。
- 管理后台新增“AI 配置”。

AI 助手页面包含：

- 会话列表。
- 当前会话消息区。
- 文本输入框。
- 图片上传入口。
- AI 结构化结果卡片。
- 保存、取消、编辑操作。

AI 配置页面包含：

- 启用开关。
- Provider 选择。
- Base URL。
- API Key 密码输入。
- 文本模型。
- 视觉模型。
- 超时时间。
- 最大图片大小。
- 保存配置。
- 测试连接。

## 结构化输出

AI 提示词要求模型返回可解析 JSON，同时允许附带面向用户的解释文本。后端必须对结构化结果做容错解析和字段校验。

计划草案格式：

```json
{
  "type": "PLAN_DRAFT",
  "advice": "建议说明",
  "plans": [
    {
      "title": "数学强化",
      "subject": "数学",
      "dailyTargetMinutes": 90,
      "remark": "优先高数和线代"
    }
  ]
}
```

错题草稿格式：

```json
{
  "type": "WRONG_QUESTION_DRAFT",
  "question": {
    "subject": "数学",
    "title": "极限计算题",
    "content": "题干内容",
    "answer": "参考答案",
    "analysis": "解析",
    "difficulty": "MEDIUM"
  }
}
```

如果 AI 输出不完整，后端返回草稿并标记缺失字段，前端要求用户补全后再保存。

## 错误处理

- AI 未启用：普通用户看到“AI 暂不可用”；管理员看到去配置的提示。
- 配置缺失：后端返回明确业务错误，不调用模型。
- API Key 错误或模型不可用：管理员测试配置时显示失败原因；普通对话只显示通用失败提示。
- 图片过大：前端和后端都拦截。
- 图片格式不支持：只允许 `jpg/jpeg/png/webp`。
- 模型超时：返回可重试提示，并保存用户消息但不保存空 AI 回复。
- 结构化输出解析失败：保存普通 AI 回复，不展示确认卡片。
- 自动保存失败：保留错题草稿并提示用户手动确认保存。

## 安全与隐私

- API Key 只允许管理员配置，不返回明文。
- 普通用户不能访问 `/api/admin/ai-config`。
- AI 会话、消息和附件都按当前用户隔离。
- 图片附件保存到受控上传目录，数据库只保存相对路径。
- 后端不能把用户 JWT、数据库连接、API Key、API Key 加密密钥或内部异常堆栈发给模型。
- 模型调用日志不能记录完整 API Key 或大段用户隐私内容。

## 测试范围

后端测试：

- AI 配置保存、脱敏返回、管理员权限。
- 未配置 AI 时助手接口返回业务错误。
- 会话和消息只能访问本人数据。
- 计划草案保存复用计划校验。
- 错题草稿保存复用错题校验，并写入 `source=AI`。
- `DRAFT_CONFIRM` 默认不自动保存错题。
- `AUTO_SAVE` 在字段完整时自动保存，字段缺失时退回草稿。

前端验证：

- `npm run build` 类型检查通过。
- AI 助手页面可创建会话、发送文本、上传图片。
- 计划草案卡片可编辑并保存。
- 错题草稿卡片可编辑并保存。
- AI 配置页面能保存并测试连接，API Key 展示脱敏。

全量验证：

- 后端执行 `mvn test`。
- 前端执行 `npm run build`。
- 接口变更同步更新 `docs/springboot-vue3-api.md`。
- 功能说明同步更新 `docs/研途助手_需求与技术设计说明书_SpringBoot_Vue3.md`。

## 后续扩展

- 学习复盘：基于学习记录、计划状态和连续达标天数生成周报。
- 资料总结：对用户上传资料生成摘要和重点。
- 错题复习计划：根据错题掌握状态和科目生成复习建议。
- 管理员运营助手：分析平台活跃度、资料审核积压和用户增长。
- 引入向量检索和资料 RAG。
