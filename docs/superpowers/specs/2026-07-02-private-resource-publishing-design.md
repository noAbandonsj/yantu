# 我的资料私有库与公共发布设计

日期：2026-07-02

## 背景

当前资料模块只有一张公共资料表 `resource`。学生上传资料后直接进入公共资料审核流，
“我的资料”页面实际展示的是自己上传到公共资料中心的记录。新的产品目标是把“我的资料”
改成个人私有资料库，和公共“资料中心”分开：用户先把文件保存为私有资料，必要时再申请
发布到公共资料中心。

历史 `resource` 数据保持不动，继续作为公共资料数据使用。新上传资料才进入私有资料库。

## 目标

- “我的资料”上传的文件默认私有，只能上传者本人查看、下载、删除。
- 公共“资料中心”仍只展示审核通过的公共资料。
- 用户可以从某条私有资料发起发布申请，申请时复制文件并创建公共资料审核记录。
- 私有资料和公共资料生命周期独立：删除私有资料不影响已经复制出去的公共资料。
- 管理员仍只审核公共资料，不直接管理用户私有资料。

## 非目标

- 不迁移或回填历史公共资料到私有资料库。
- 不做发布申请历史时间线；“我的资料”只展示最新一次发布申请状态。
- 不允许在 `APPROVED` 或 `PENDING` 状态下重复申请发布同一条私有资料。
- 不引入对象存储、异步任务或复杂版本管理。

## 数据模型

新增 `private_resource` 表，用于私有资料库：

```text
id
user_id
title
category
description
original_name
storage_path
file_size
file_type
created_at
updated_at
```

字段约定：

- `user_id` 绑定当前 JWT 用户。
- `storage_path` 只存相对路径，文件存储在 `upload.root` 下的私有资料目录。
- 扩展名白名单复用公共资料上传规则。

公共 `resource` 表新增：

```text
source_private_resource_id BIGINT NULL
```

含义：

- 历史公共资料该字段为 `NULL`。
- 从私有资料申请发布生成的公共副本记录该字段。
- “我的资料”列表通过该字段找到当前私有资料的最新公共发布状态。

## 状态规则

私有资料自身不走审核状态；它始终是用户私有文件。

“我的资料”页面展示的发布状态来自最新公共副本：

| 展示状态 | 条件 | 用户操作 |
|---|---|---|
| 未发布 | 没有对应公共副本 | 可申请发布 |
| 待审核 | 最新公共副本为 `PENDING` | 不可重复申请 |
| 已发布 | 最新公共副本为 `APPROVED` | 不可重复申请 |
| 已拒绝 | 最新公共副本为 `REJECTED` | 显示拒绝原因，可重新申请 |
| 已下架 | 最新公共副本为 `OFFLINE` | 可重新申请 |

重新申请发布会复制文件并创建新的 `resource(PENDING)` 记录。列表状态取最新一条公共副本。

## 后端接口

新增私有资料接口前缀：`/api/private-resources`。

### GET /api/private-resources

分页读取当前用户的私有资料。支持：

- `page`
- `size`
- `keyword`
- `category`
- `publishStatus`

响应记录包含私有资料字段和最新发布状态：

```json
{
  "id": 1,
  "title": "数学错题整理",
  "category": "数学",
  "description": "个人复盘资料",
  "originalName": "math.pdf",
  "fileType": "pdf",
  "fileSize": 1024,
  "publishStatus": "REJECTED",
  "rejectReason": "描述不完整",
  "createdAt": "2026-07-02T10:00:00"
}
```

### POST /api/private-resources

上传私有资料。请求为 `multipart/form-data`，包含：

- `title`
- `category`
- `description`
- `file`

后端从 JWT 获取用户身份，写入 `private_resource`。

### GET /api/private-resources/{id}/download

下载当前用户自己的私有资料。只按 `private_resource.user_id` 校验权限，不受公共发布状态影响。

### DELETE /api/private-resources/{id}

删除当前用户自己的私有资料和私有文件。删除私有资料不影响已经创建的公共资料副本。

### POST /api/private-resources/{id}/publish-requests

从私有资料申请发布到公共资料中心。请求体包含公开展示字段：

```json
{
  "title": "数学错题整理",
  "category": "数学",
  "description": "适合强化阶段复盘使用"
}
```

后端处理：

1. 校验私有资料属于当前用户。
2. 校验最新公共副本状态；若为 `PENDING` 或 `APPROVED`，返回 409。
3. 复制私有文件到公共资料目录。
4. 创建 `resource` 记录，状态为 `PENDING`，`source_private_resource_id` 指向私有资料。
5. 公共记录创建失败时清理已复制的公共文件。

## 现有接口保留

- `/api/resources` 继续作为公共资料中心接口，只展示 `APPROVED` 公共资料。
- `/api/admin/resources` 继续作为管理员公共资料审核接口。
- 旧 `GET /api/resources/mine` 可保留兼容，但前端“我的资料”改用 `/api/private-resources`。

## 前端设计

新增 `frontend/src/api/privateResources.ts`：

- `listPrivateResources`
- `uploadPrivateResource`
- `downloadPrivateResource`
- `deletePrivateResource`
- `requestPrivateResourcePublish`

`frontend/src/api/resources.ts` 保留公共资料接口。

`MyResourcesView.vue` 改为私有资料库页面：

- 页面内提供私有资料上传入口。
- 表格展示标题、分类、类型、大小、上传时间、发布状态、拒绝原因。
- 操作列提供：
  - 下载
  - 删除
  - 申请发布
  - 重新申请
- 申请发布弹窗默认带入私有资料标题、分类、描述，提交前可修改。

`ResourceListView.vue` 保持公共资料中心页面，只展示审核通过的公共资料。

## 错误处理

- 私有资料接口对非本人资料统一返回“资料不存在”。
- 上传和发布复制均要校验路径仍在 `upload.root` 下，防止路径穿越。
- 私有上传失败不创建数据库记录。
- 申请发布复制文件失败不创建公共资料记录。
- 公共资料记录创建失败时，best-effort 删除已复制文件。
- 删除私有资料时，磁盘删除失败不阻塞数据库删除，行为与公共资料删除保持一致。

## 测试计划

后端新增 `PrivateResourceServiceTest`：

- 上传私有资料写入当前用户。
- 非法扩展名被拒绝。
- 只能读取、下载、删除自己的私有资料。
- 删除私有资料清理私有文件。
- 申请发布会复制文件并创建 `resource(PENDING)`。
- `PENDING` / `APPROVED` 状态下不能重复申请。
- `REJECTED` / `OFFLINE` 状态下可以重新申请。
- 公共记录创建失败时清理已复制文件。

保留并补充 `ResourceServiceTest`：

- 公共资料列表仍只展示 `APPROVED`。
- 管理员审核仍只作用于公共 `resource`。

前端验证：

- `npm run build`。
- 私有资料页面的上传、下载、删除、申请发布表单类型检查通过。

全量验证：

- 后端每个任务后运行 `mvn test`。
- 前端每个任务后运行 `npm run build`。
- 接口和字段变化同步更新 `docs/springboot-vue3-api.md`。

