---
date: 2026-06-27
topic: 系统设置
status: pending-review
---

# 系统设置 — 设计

## 目标

新增个人系统设置页面，让每个登录用户可以在数据库中保存自己的学习科目、默认学习偏好、进入系统后的背景音乐和界面主题。设置必须按当前用户隔离，换设备登录后仍可同步。

## 现状

- 当前没有独立的系统设置模块，也没有 `/settings` 路由。
- 科目目前是 `study_plan`、`study_record`、`wrong_question` 等表里的自由文本字段，前端表单也以 `el-input` 为主。
- 主题已经由 `frontend/src/stores/theme.ts` 管理，并持久化到 `localStorage.yantu-theme`。该本地值需要保留，用于首屏主题应用和减少刷新闪烁。
- 顶栏现有 `ThemeDrawer.vue` 作为外观入口，内容可被系统设置页替代或复用。
- 后端没有用户偏好表。若要跨设备同步，需要新增数据库表和 `/api/settings` 接口。

## 功能范围

首版包含：

- 学习科目：用户维护自己的科目列表，至少保留一个科目。
- 默认科目：新建计划、启动番茄钟、新增错题时优先填入。
- 音乐设置：从内置背景音乐中选择一首；开启后进入已登录系统时自动尝试播放。
- 学习偏好：默认番茄钟时长。
- 外观设置：主题选择整合到系统设置页，并继续兼容现有主题机制。

首版不包含：

- 不支持音乐上传。
- 不支持外部音乐链接。
- 不做管理员统一配置。
- 不改变 JWT、Spring Security、前后端分离架构或现有主题 token 体系。

## 数据模型

新增表 `system_setting`，一名用户一条记录。用户身份只从 JWT 中的 `LoginUser.id()` 获取，前端不传 `userId`。

```sql
CREATE TABLE system_setting (
  id BIGINT PRIMARY KEY AUTO_INCREMENT,
  user_id BIGINT NOT NULL,
  subjects_json JSON NOT NULL,
  default_subject VARCHAR(30) NULL,
  music_id VARCHAR(50) NOT NULL DEFAULT 'none',
  music_enabled TINYINT(1) NOT NULL DEFAULT 0,
  default_pomodoro_minutes INT NOT NULL DEFAULT 25,
  theme VARCHAR(30) NOT NULL DEFAULT 'ink',
  created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
  updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  UNIQUE KEY uk_system_setting_user (user_id),
  CONSTRAINT fk_system_setting_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
  CONSTRAINT ck_system_setting_pomodoro CHECK (default_pomodoro_minutes BETWEEN 1 AND 180)
) ENGINE=InnoDB;
```

字段说明：

- `subjects_json` 保存科目数组，例如 `["数学","英语","政治","专业课"]`。
- `default_subject` 为空或必须存在于 `subjects_json`。
- `music_id` 只保存内置曲目标识，不保存物理路径。
- `music_enabled` 控制进入系统后是否自动尝试播放背景音乐。
- `theme` 保存用户选择的主题，与前端 `localStorage.yantu-theme` 同步。

默认设置：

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

## 后端接口

新增 `settings` 模块：

- `SystemSettingController`
- `SystemSettingService`
- `SystemSetting`
- `SystemSettingMapper`
- `SystemSettingRequest`
- `SystemSettingResponse`

接口：

```http
GET /api/settings
PUT /api/settings
```

`GET /api/settings` 返回当前登录用户的设置；若数据库中没有记录，返回默认设置，不强制立即插表。

`PUT /api/settings` 整体保存当前登录用户的设置。存在记录则更新，不存在则插入。保存逻辑必须按 `user_id` 唯一约束隔离，不信任客户端权限字段。

响应示例：

```json
{
  "code": 200,
  "message": "success",
  "data": {
    "subjects": ["数学", "英语", "政治", "专业课"],
    "defaultSubject": "数学",
    "musicId": "rain",
    "musicEnabled": true,
    "defaultPomodoroMinutes": 25,
    "theme": "ink"
  },
  "traceId": null
}
```

服务端校验：

- 科目列表不能为空。
- 单个科目去首尾空格后不能为空，最长 30 个字符。
- 科目列表去重后保存；重复科目不重复入库。
- `defaultSubject` 为空或必须存在于科目列表。
- `musicId` 必须是内置曲目：`none`、`rain`、`lofi`、`library`。
- `defaultPomodoroMinutes` 必须在 1 到 180 之间。
- `theme` 必须是现有主题：`ink`、`night`、`grid`、`sakura`。

`subjects_json` 使用 Jackson `ObjectMapper` 序列化和反序列化，避免手写 JSON 字符串拼接。

## 前端架构

新增 API 模块：

- `frontend/src/api/settings.ts`

新增 Pinia store：

- `frontend/src/stores/settings.ts`

store 职责：

- 登录后或进入 `MainLayout` 时加载 `GET /api/settings`。
- 保存设置时调用 `PUT /api/settings`。
- 对外提供 `subjects`、`defaultSubject`、`musicId`、`musicEnabled`、`defaultPomodoroMinutes`、`theme`。
- 设置加载成功后同步调用现有 `theme.setTheme(settings.theme)`，保持数据库和本地主题一致。

新增页面：

- `frontend/src/views/settings/SystemSettingsView.vue`
- 路由 `/settings`
- 侧边栏菜单名称“系统设置”
- 右上角用户下拉菜单增加“系统设置”

页面沿用现有 `PageHeader + el-card` 风格，不做独立视觉体系。

## 页面交互

系统设置页分为四个区块。

### 学习科目

- 展示用户科目列表。
- 支持新增、重命名、删除。
- 至少保留一个科目。
- 删除当前默认科目时，自动把默认科目切换到剩余列表第一项，或在保存前提示用户选择新的默认科目。
- 保存前统一去重和裁剪空白字符。

### 默认偏好

- 默认科目：`el-select`，选项来自科目列表。
- 默认番茄钟时长：`el-input-number`，范围 1 到 180。

### 音乐

内置曲目：

- `none`：无音乐
- `rain`：雨声自习室
- `lofi`：轻音乐专注
- `library`：图书馆白噪音

交互：

- 用户选择曲目并设置“进入系统自动播放”开关。
- 登录后进入 `MainLayout`，若 `musicEnabled=true` 且 `musicId != 'none'`，前端尝试播放对应内置音频。
- 浏览器可能因自动播放策略阻止播放。播放失败时不报系统错误，改为在顶栏或设置页显示“播放背景音乐”按钮，用户点击后再播放。
- 背景音乐循环播放，用户关闭开关或选择“无音乐”后停止播放。

### 外观

- 复用 `theme.themes` 数据展示主题选项。
- 用户切换主题时立即调用 `theme.setTheme()`，页面即时换肤。
- 保存时同步写入后端 `theme` 字段。
- `localStorage.yantu-theme` 继续保留，用于刷新后的首屏主题。

## 跨页面生效

计划、番茄钟、错题页面的科目输入从普通 `el-input` 改为：

```vue
<el-select filterable allow-create />
```

行为：

- 下拉选项来自 `settings.subjects`。
- 仍允许用户手输临时科目，兼容历史自由文本数据。
- 新建计划、启动番茄钟、新增错题时，如果本地表单科目为空，则自动填入 `settings.defaultSubject`。
- 番茄钟启动表单的默认时长从 `settings.defaultPomodoroMinutes` 读取。

资料中心的 `category` 字段本次不强制绑定学习科目，避免改变现有资料分类语义。

## 文件与静态资源

内置音乐文件放在前端静态资源目录中，使用固定映射表引用：

- `rain`
- `lofi`
- `library`

`none` 不对应文件。音乐选择只保存枚举标识，不保存 URL 或路径到数据库。

## 文档更新

需要同步更新：

- `docs/springboot-vue3-api.md`：新增 `/api/settings` 接口说明。
- `docs/研途助手_需求与技术设计说明书_SpringBoot_Vue3.md`：新增系统设置功能、页面路由、数据表。
- `backend/src/main/resources/db/schema.sql`：新增 `system_setting` 表。
- `backend/src/main/resources/db/seed-dev.sql`：可为开发账号插入默认设置。

## 测试

后端单元测试：

- 无设置记录时返回默认设置。
- 保存合法设置成功。
- 默认科目不在科目列表中时拒绝。
- 非法 `musicId` 拒绝。
- 非法 `theme` 拒绝。
- 保存时使用当前登录用户 id，不接受请求体中的用户身份字段。

前端验证：

- `npm run build` 通过。
- 登录后系统设置自动加载。
- 修改科目后，计划、番茄钟、错题表单下拉可见。
- 修改默认科目后，新建表单自动带入。
- 修改默认番茄钟时长后，番茄钟启动表单默认值更新。
- 修改主题后立即生效，刷新后仍保持。
- 开启音乐后重新进入系统会尝试播放；如果浏览器拦截，出现可点击的播放入口。

后端验证：

```powershell
cd backend
mvn test
```

前端验证：

```powershell
cd frontend
npm run build
```

## 风险与处理

- 浏览器自动播放限制：捕获播放失败，不作为业务错误；提供用户手动播放入口。
- 主题首屏闪烁：继续保留 `localStorage.yantu-theme`，数据库设置加载完成后再同步校正。
- 历史自由文本科目：表单使用 `allow-create`，不强制迁移旧数据。
- JSON 字段兼容性：项目要求 MySQL 8.x，`JSON` 字段可用；若后续需兼容更低版本，可改为 `TEXT`，但当前不为 MySQL 5.7 做兼容。

## 范围外

- 音乐上传和存储清理。
- 外部音乐链接。
- 管理员统一下发设置。
- 把资料分类强制改为学习科目。
- 新增主题。
- 改造登录认证、JWT 或 Session 策略。
