# 全局常驻番茄钟胶囊 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 让运行中的番茄钟在所有页面顶栏常驻可见、可就地完成/取消；无运行记录时不显示。

**Architecture:** 提取单例 composable `usePomodoro` 共享状态（后端 running 为唯一真相源），`PomodoroView` 复用它，新增 `PomodoroPill` 顶栏胶囊组件由 `MainLayout` 挂载并负责 `loadRunning/stopTick` 生命周期。

**Tech Stack:** Vue 3 `<script setup>` + TypeScript + Element Plus（`el-popover`/`el-button`/`el-icon`）+ `@element-plus/icons-vue`。

## Global Constraints

- 复用 `frontend/src/api/study.ts` 现有 `getRunning / startTimer / completeTimer / cancelTimer` 与 `StudyRecord` 类型，不改后端。
- 错误处理沿用现有 `PomodoroView` 文案：加载失败 `'加载运行中的番茄钟失败'`；启动/完成/取消默认 `'启动失败'/'完成失败'/'取消失败'`，优先取 `err.response.data.message`。
- 倒计时归零不自动完成，停在 `00:00`。
- 样式用 CSS 变量（`--cinnabar`/`--surface`/`--line`/`--ink-faint`/`--font-mono`），与现有 `.icon-btn` 风格协调。

---

## File Structure

- Create: `frontend/src/composables/usePomodoro.ts` — 单例状态 + 倒计时 + API 操作
- Create: `frontend/src/components/PomodoroPill.vue` — 顶栏常驻胶囊（popover 完成/取消）
- Modify: `frontend/src/views/study/PomodoroView.vue` — 复用 composable，删除重复逻辑
- Modify: `frontend/src/layouts/MainLayout.vue` — 挂载胶囊，挂 `loadRunning/stopTick` 生命周期

---

### Task 1: 单例 composable `usePomodoro`

**Files:**
- Create: `frontend/src/composables/usePomodoro.ts`

**Interfaces:**
- Consumes: `getRunning, startTimer, completeTimer, cancelTimer, type StudyRecord, type TimerStartRequest` from `../api/study`
- Produces: `usePomodoro()` 返回 `{ running, remaining, display, isActive, starting, completing, cancelling, start, complete, cancel, loadRunning, stopTick }`

- [ ] **Step 1: Create the composable**

```ts
import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getRunning, startTimer, completeTimer, cancelTimer,
  type StudyRecord, type TimerStartRequest
} from '../api/study'

// 模块级单例状态：所有调用者共享同一份，避免重复轮询与状态不一致。
const running = ref<StudyRecord | null>(null)
const remaining = ref(0)
const starting = ref(false)
const completing = ref(false)
const cancelling = ref(false)
let tickHandle: ReturnType<typeof setInterval> | null = null

const display = computed(() => {
  const m = Math.floor(remaining.value / 60)
  const s = remaining.value % 60
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
})

const isActive = computed(() => running.value != null)

function errMsg(err: unknown, fallback: string) {
  return (err as { response?: { data?: { message?: string } } })?.response?.data?.message || fallback
}

// 按服务器 startTime 计算剩余，保证刷新后依然正确。
function recompute() {
  if (!running.value) return
  const elapsed = Math.floor((Date.now() - Date.parse(running.value.startTime)) / 1000)
  const total = (running.value.plannedMinutes ?? 0) * 60
  remaining.value = Math.max(0, total - elapsed)
}

function startTick() {
  stopTick()
  tickHandle = setInterval(recompute, 1000)
}

function stopTick() {
  if (tickHandle) {
    clearInterval(tickHandle)
    tickHandle = null
  }
}

async function loadRunning() {
  try {
    running.value = await getRunning()
    if (running.value) {
      recompute()
      startTick()
    }
  } catch (err: unknown) {
    ElMessage.error('加载运行中的番茄钟失败')
  }
}

async function start(data: TimerStartRequest) {
  starting.value = true
  try {
    running.value = await startTimer(data)
    recompute()
    startTick()
    ElMessage.success('番茄钟已开始')
  } catch (err: unknown) {
    ElMessage.error(errMsg(err, '启动失败'))
  } finally {
    starting.value = false
  }
}

async function complete() {
  if (!running.value) return
  completing.value = true
  try {
    await completeTimer(running.value.id)
    ElMessage.success('已完成本次番茄钟')
    running.value = null
    stopTick()
  } catch (err: unknown) {
    ElMessage.error(errMsg(err, '完成失败'))
  } finally {
    completing.value = false
  }
}

async function cancel() {
  if (!running.value) return
  cancelling.value = true
  try {
    await cancelTimer(running.value.id)
    ElMessage.info('已取消番茄钟')
    running.value = null
    stopTick()
  } catch (err: unknown) {
    ElMessage.error('取消失败')
  } finally {
    cancelling.value = false
  }
}

export function usePomodoro() {
  return {
    running, remaining, display, isActive,
    starting, completing, cancelling,
    start, complete, cancel, loadRunning, stopTick,
  }
}
```

- [ ] **Step 2: Type-check**

Run: `cd frontend && npx vue-tsc --noEmit`
Expected: no new errors

- [ ] **Step 3: Commit**

```bash
git add frontend/src/composables/usePomodoro.ts
git commit -m "feat: extract usePomodoro singleton composable"
```

---

### Task 2: `PomodoroView` 复用 composable

**Files:**
- Modify: `frontend/src/views/study/PomodoroView.vue`

**Interfaces:**
- Consumes: `usePomodoro()` from Task 1
- Produces: 行为不变的 `/pomodoro` 页

- [ ] **Step 1: Replace script section**

Replace the entire `<script setup>` block (lines 33–139) with:

```ts
<script setup lang="ts">
import { reactive } from 'vue'
import { usePomodoro } from '../../composables/usePomodoro'
import PageHeader from '../../components/PageHeader.vue'

const {
  running, display, starting, completing, cancelling,
  start, complete, cancel,
} = usePomodoro()

// 表单状态仅本页需要，保留在本地。
const startForm = reactive({ subject: '', plannedMinutes: 25 })
</script>
```

模板中 `startForm.subject` / `startForm.plannedMinutes` / `start` 等引用名不变，模板无需改动；`<style scoped>` 不变。

- [ ] **Step 2: Type-check**

Run: `cd frontend && npx vue-tsc --noEmit`
Expected: no new errors

- [ ] **Step 3: Commit**

```bash
git add frontend/src/views/study/PomodoroView.vue
git commit -m "refactor: PomodoroView reuses usePomodoro composable"
```

---

### Task 3: `PomodoroPill` 顶栏胶囊组件

**Files:**
- Create: `frontend/src/components/PomodoroPill.vue`

**Interfaces:**
- Consumes: `usePomodoro()` from Task 1
- Produces: `<PomodoroPill />` 组件，`isActive` 为假时不渲染

- [ ] **Step 1: Create component**

```vue
<template>
  <el-popover v-if="isActive" trigger="click" placement="bottom" :width="240">
    <template #reference>
      <span class="pill">
        <el-icon class="pill__icon"><Timer /></el-icon>
        <span class="pill__time">{{ display }}</span>
        <span class="pill__subject">{{ running?.subject }}</span>
      </span>
    </template>
    <div class="pom-pop">
      <div class="pom-pop__time">{{ display }}</div>
      <div class="pom-pop__meta">科目：{{ running?.subject }} · 计划 {{ running?.plannedMinutes }} 分钟</div>
      <div class="pom-pop__actions">
        <el-button type="success" size="small" :loading="completing" @click="complete">完成</el-button>
        <el-button size="small" :loading="cancelling" @click="cancel">取消</el-button>
      </div>
    </div>
  </el-popover>
</template>

<script setup lang="ts">
import { Timer } from '@element-plus/icons-vue'
import { usePomodoro } from '../composables/usePomodoro'

const {
  running, display, isActive, completing, cancelling,
  complete, cancel,
} = usePomodoro()
</script>

<style scoped>
.pill {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 12px;
  border-radius: var(--radius-pill);
  border: 1px solid var(--line);
  background: var(--surface);
  color: var(--cinnabar);
  cursor: pointer;
  font-size: var(--fs-sm);
  transition: border-color 0.15s ease, color 0.15s ease, background 0.15s ease;
}
.pill:hover {
  border-color: var(--cinnabar);
  background: var(--surface-2);
}
.pill__icon { font-size: 15px; }
.pill__time {
  font-family: var(--font-mono);
  font-variant-numeric: tabular-nums;
  font-weight: 600;
  letter-spacing: 0.02em;
}
.pill__subject {
  color: var(--ink-faint);
  max-width: 80px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.pom-pop { text-align: center; padding: 4px 0; }
.pom-pop__time {
  font-size: 40px;
  font-weight: 700;
  color: var(--cinnabar);
  font-family: var(--font-mono);
  font-variant-numeric: tabular-nums;
  line-height: 1;
  letter-spacing: 0.02em;
}
.pom-pop__meta { color: var(--ink-faint); margin: 10px 0 18px; font-size: var(--fs-sm); }
.pom-pop__actions { display: flex; gap: 10px; justify-content: center; }
</style>
```

- [ ] **Step 2: Type-check**

Run: `cd frontend && npx vue-tsc --noEmit`
Expected: no new errors

- [ ] **Step 3: Commit**

```bash
git add frontend/src/components/PomodoroPill.vue
git commit -m "feat: add PomodoroPill header component"
```

---

### Task 4: `MainLayout` 挂载胶囊与生命周期

**Files:**
- Modify: `frontend/src/layouts/MainLayout.vue`

**Interfaces:**
- Consumes: `PomodoroPill` (Task 3), `usePomodoro` (Task 1)
- Produces: 所有页面顶栏可见的常驻胶囊；会话级 `loadRunning`/`stopTick`

- [ ] **Step 1: Add pill to header template**

In `header__right`, insert `<PomodoroPill />` before the theme tooltip block:

```vue
<div class="header__right">
  <PomodoroPill />
  <el-tooltip content="主题与外观" placement="bottom">
    ...
```

- [ ] **Step 2: Update script**

Change the import line to add `onMounted, onUnmounted`:

```ts
import { computed, ref, onMounted, onUnmounted } from 'vue'
```

Add imports after `ThemeDrawer` import:

```ts
import PomodoroPill from '../components/PomodoroPill.vue'
import { usePomodoro } from '../composables/usePomodoro'
```

After `const themeDrawer = ref(false)`, add:

```ts
const { loadRunning, stopTick } = usePomodoro()
onMounted(loadRunning)
onUnmounted(stopTick)
```

- [ ] **Step 3: Type-check & build**

Run: `cd frontend && npx vue-tsc --noEmit && npm run build`
Expected: build succeeds

- [ ] **Step 4: Commit**

```bash
git add frontend/src/layouts/MainLayout.vue
git commit -m "feat: mount PomodoroPill in MainLayout header"
```

---

### Task 5: 手动验证

- [ ] **Step 1: 启动前后端，逐项验证**

1. `/pomodoro` 启动番茄钟 → 切到其它页面 → 顶栏主题按钮左侧出现胶囊并正确倒计时。
2. 胶囊 popover 内"完成/取消" → 胶囊消失；返回 `/pomodoro` 页状态已同步（无运行记录）。
3. 在 `/pomodoro` 页完成/取消 → 其它页面胶囊消失。
4. 倒计时归零 → 停在 `00:00`，不自动完成。
5. 刷新页面 → 胶囊按服务器 `startTime` 重新计算恢复。
