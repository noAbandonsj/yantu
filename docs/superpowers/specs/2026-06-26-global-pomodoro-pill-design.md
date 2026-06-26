---
date: 2026-06-26
topic: 全局常驻番茄钟胶囊
status: approved
---

# 全局常驻番茄钟胶囊 — 设计

## 目标

让运行中的番茄钟在所有页面可见、可就地完成/取消。没有运行中的番茄钟时不显示任何东西，也不提供就地启动入口（启动仍走 `/pomodoro` 页）。

## 现状

- 番茄钟是独立页面 `/pomodoro`（`frontend/src/views/study/PomodoroView.vue`），运行状态来自后端 `GET /api/study-records/running`，每次进入页面拉取并按服务器 `startTime` 本地 tick 计算剩余。
- `MainLayout.vue` 是所有登录后页面的共用外壳（侧边栏 + 顶栏 + `<router-view />`），顶栏右侧现有主题按钮与用户菜单。
- 相关 API 已封装在 `frontend/src/api/study.ts`：`getRunning / startTimer / completeTimer / cancelTimer`，及 `StudyRecord` 类型。

## 架构

提取单例 composable 共享状态，避免常驻胶囊与 `/pomodoro` 页各持一份状态导致不一致或重复轮询。

### 新文件：`frontend/src/composables/usePomodoro.ts`

模块级单例 composable。状态与函数在模块作用域声明，所有调用者共享同一份 reactive。

**单例状态**

- `running: Ref<StudyRecord | null>` — 当前运行中的番茄钟记录
- `remaining: Ref<number>` — 剩余秒数
- `starting / completing / cancelling: Ref<boolean>` — 各操作加载态
- 模块级 `tickHandle: ReturnType<typeof setInterval> | null`

**派生**

- `display` computed — `MM:SS` 格式（`padStart(2, '0')`）
- `isActive` computed — `running.value != null`

**核心函数**

- `recompute()` — 沿用现有算法：`remaining = max(0, plannedMinutes*60 - floor((now - startTime)/1000))`
- `startTick() / stopTick()` — `setInterval(recompute, 1000)` 与清理
- `loadRunning()` — `getRunning()`，有运行记录则 `recompute()` + `startTick()`
- `start({ subject, plannedMinutes })` — `startTimer`，更新 `running`，`recompute()` + `startTick()`
- `complete()` — `completeTimer(running.id)`，清空 `running` + `stopTick()`
- `cancel()` — `cancelTimer(running.id)`，清空 `running` + `stopTick()`

错误处理沿用现有 `PomodoroView` 行为：`loadRunning` 失败 `ElMessage.error('加载运行中的番茄钟失败')`；`start/complete/cancel` 失败读取 `err.response.data.message` 并 `ElMessage.error`，默认文案分别为"启动失败/完成失败/取消失败"。

**生命周期挂载点**

单例状态不随组件销毁，需在应用外壳层挂载/卸载：
- `MainLayout` `onMounted` 调 `loadRunning()`
- `MainLayout` `onUnmounted` 调 `stopTick()`

（`MainLayout` 即登录会话外壳，挂载期覆盖整个会话。）

### 改造 `PomodoroView.vue`

删除本地重复的 `running/remaining/display/recompute/tick/loadRunning/start/complete/cancel`，改为从 `usePomodoro()` 解构这些。`startForm`（`{ subject, plannedMinutes }`）保留在页面本地——只有该页需要表单状态。模板与 `<style scoped>` 基本不变（`startForm` 引用名一致，模板无需改动）。

## UI 组件

### 新文件：`frontend/src/components/PomodoroPill.vue`

常驻顶栏胶囊。放在 `MainLayout` 的 `header__right` 内、主题按钮左侧。内部用 `v-if="isActive"` 决定渲染——`isActive` 为假时完全不占位。

**结构**

```vue
<el-popover trigger="click" placement="bottom" :width="240">
  <template #reference>
    <span class="pill">
      <el-icon><Timer /></el-icon>
      <span class="pill__time">{{ display }}</span>
      <span class="pill__subject">{{ running.subject }}</span>
    </span>
  </template>
  <div class="pom-pop">
    <div class="pom-pop__time">{{ display }}</div>
    <div class="pom-pop__meta">科目：{{ running.subject }} · 计划 {{ running.plannedMinutes }} 分钟</div>
    <div class="pom-pop__actions">
      <el-button type="success" size="small" :loading="completing" @click="complete">完成</el-button>
      <el-button size="small" :loading="cancelling" @click="cancel">取消</el-button>
    </div>
  </div>
</el-popover>
```

从 `usePomodoro()` 解构 `display / running / completing / cancelling / complete / cancel`。模板内对 `running.subject` 等的访问在外层 `v-if="isActive"` 保护下进行。

**行为**

- 点击胶囊 → 弹出 popover，显示大号倒计时 + 科目/计划时长 + 完成/取消按钮。仅完成/取消，无跳转链接。
- 完成/取消后单例 `running` 清空 → `isActive` 转 false → 胶囊消失，popover 随之关闭。
- `remaining` 归零时不自动完成，停在 `00:00`（与现有 `/pomodoro` 页行为一致）。
- 不提供就地启动入口。

**样式**

- 胶囊：`--cinnabar` 文字色 + `--surface` 底 + `--line` 边的小圆角胶囊；hover 时边框/文字加深，与现有 `.icon-btn` 风格协调。
- 倒计时数字：`font-variant-numeric: tabular-nums` + `var(--font-mono)`，避免抖动。
- 字号控制在顶栏高度内（header 60px）。

### `MainLayout.vue` 改动

- `header__right` 内、主题 tooltip 按钮前插入 `<PomodoroPill />`（`v-if` 由组件内部处理）。
- `import PomodoroPill`；`import { usePomodoro }`；`onMounted` 调 `loadRunning()`、`onUnmounted` 调 `stopTick()`。

## 数据流

后端 running 记录是唯一真相源 → 单例 `running` → 胶囊与 `/pomodoro` 页订阅同一份。任一处完成/取消 → 单例更新 → 两边即时同步。tick 仅一份，不重复轮询。

## 测试

- 手动验证：
  1. 在 `/pomodoro` 启动番茄钟 → 切到其它页面 → 顶栏出现胶囊并倒计时正确。
  2. 胶囊 popover 内"完成/取消" → 胶囊消失；返回 `/pomodoro` 页状态已同步（无运行记录）。
  3. 在 `/pomodoro` 页完成/取消 → 其它页面胶囊消失。
  4. 倒计时归零 → 停在 00:00，不自动完成。
  5. 刷新页面 → 胶囊按服务器 `startTime` 重新计算并恢复（不在 00:00 复活错误状态）。

## 范围外

- 不就地启动番茄钟（无运行记录时不显示任何 UI）。
- 不自动完成/通知。
- 不改动后端 API。
