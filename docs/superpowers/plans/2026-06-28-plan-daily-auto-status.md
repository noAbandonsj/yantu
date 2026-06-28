# 学习计划每日自动状态 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将学习计划从手动完成状态改为按每日学习记录自动计算“今日状态”，并新增连续达标天数。

**Architecture:** 后端继续以 `study_plan` 为计划基础数据，以 `study_record.status='COMPLETED'` 聚合每日完成分钟数。`study_plan.status` 兼容保留但前端计划页不再使用；`GET /api/plans` 返回 `todayStatus` 和 `streakDays` 作为页面状态来源，手动状态接口下线。

**Tech Stack:** JDK 17, Spring Boot 3.3.2, MyBatis-Plus 3.5.7, JUnit 5 + Mockito, Vue 3.4, TypeScript 5, Element Plus 2.7, Vite 5。

---

## File Structure

- `backend/src/test/java/com/yantu/plan/service/PlanServiceTest.java`：先写失败测试，覆盖今日达标状态和连续达标天数。
- `backend/src/main/java/com/yantu/plan/vo/PlanResponse.java`：新增响应字段 `todayStatus`、`streakDays`。
- `backend/src/main/java/com/yantu/plan/service/PlanService.java`：聚合计划学习记录，计算今日状态、今日进度和连续达标天数；删除 `updateStatus`。
- `backend/src/main/java/com/yantu/plan/controller/PlanController.java`：删除 `PATCH /api/plans/{id}/status`。
- `backend/src/main/java/com/yantu/plan/dto/PlanStatusRequest.java`：删除不再使用的 DTO。
- `frontend/src/api/plans.ts`：Plan 类型新增 `todayStatus`、`streakDays`，删除 `updatePlanStatus`。
- `frontend/src/views/plan/PlanListView.vue`：移除状态筛选和“完成”按钮，展示自动今日状态和连续达标天数。
- `docs/springboot-vue3-api.md`：同步计划响应字段，并删除状态接口说明。
- `docs/研途助手_需求与技术设计说明书_SpringBoot_Vue3.md`：同步学习计划状态由每日记录自动计算。

---

### Task 1: Backend Red Tests

**Files:**
- Modify: `backend/src/test/java/com/yantu/plan/service/PlanServiceTest.java`

- [x] **Step 1: Add failing tests for automatic daily status and streak**

Add these tests to `PlanServiceTest`:

```java
@Test
void listMarksTodayCompletedWhenTodayTargetReached() {
    StudyPlan plan = plan(8L, 60);
    Page<StudyPlan> page = pageOf(plan);
    when(planMapper.selectPage(any(Page.class), any(Wrapper.class))).thenReturn(page);
    when(recordMapper.selectList(any(Wrapper.class))).thenReturn(List.of(completedRecord(8L, 60)));

    PlanResponse response = planService.list(1L, 1, 10, null, null).records().get(0);

    assertThat(response.todayStatus()).isEqualTo("COMPLETED");
    assertThat(response.streakDays()).isEqualTo(1);
}

@Test
void listKeepsPreviousStreakWhenTodayIsIncomplete() {
    StudyPlan plan = plan(8L, 60);
    Page<StudyPlan> page = pageOf(plan);
    when(planMapper.selectPage(any(Page.class), any(Wrapper.class))).thenReturn(page);
    StudyRecord today = completedRecord(8L, 20);
    StudyRecord yesterday = completedRecord(8L, 60);
    yesterday.setStudyDate(LocalDate.now().minusDays(1));
    StudyRecord twoDaysAgo = completedRecord(8L, 80);
    twoDaysAgo.setStudyDate(LocalDate.now().minusDays(2));
    StudyRecord threeDaysAgo = completedRecord(8L, 30);
    threeDaysAgo.setStudyDate(LocalDate.now().minusDays(3));
    when(recordMapper.selectList(any(Wrapper.class))).thenReturn(List.of(today, yesterday, twoDaysAgo, threeDaysAgo));

    PlanResponse response = planService.list(1L, 1, 10, null, null).records().get(0);

    assertThat(response.todayStatus()).isEqualTo("IN_PROGRESS");
    assertThat(response.streakDays()).isEqualTo(2);
}

@Test
void listCountsTodayInStreakWhenTodayIsCompleted() {
    StudyPlan plan = plan(8L, 60);
    Page<StudyPlan> page = pageOf(plan);
    when(planMapper.selectPage(any(Page.class), any(Wrapper.class))).thenReturn(page);
    StudyRecord today = completedRecord(8L, 60);
    StudyRecord yesterday = completedRecord(8L, 70);
    yesterday.setStudyDate(LocalDate.now().minusDays(1));
    StudyRecord twoDaysAgo = completedRecord(8L, 59);
    twoDaysAgo.setStudyDate(LocalDate.now().minusDays(2));
    when(recordMapper.selectList(any(Wrapper.class))).thenReturn(List.of(today, yesterday, twoDaysAgo));

    PlanResponse response = planService.list(1L, 1, 10, null, null).records().get(0);

    assertThat(response.todayStatus()).isEqualTo("COMPLETED");
    assertThat(response.streakDays()).isEqualTo(2);
}

private StudyPlan plan(Long id, int dailyTargetMinutes) {
    StudyPlan plan = new StudyPlan();
    plan.setId(id);
    plan.setUserId(1L);
    plan.setTitle("数学强化");
    plan.setSubject("数学");
    plan.setDailyTargetMinutes(dailyTargetMinutes);
    plan.setStatus("ACTIVE");
    return plan;
}

private Page<StudyPlan> pageOf(StudyPlan plan) {
    Page<StudyPlan> page = Page.of(1, 10);
    page.setRecords(List.of(plan));
    page.setTotal(1);
    return page;
}
```

- [x] **Step 2: Run backend plan tests and verify RED**

Run:

```powershell
$env:JAVA_HOME='D:\Java\jdk17'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn -f backend/pom.xml -Dtest=PlanServiceTest test
```

Expected: compilation fails because `PlanResponse.todayStatus()` and `PlanResponse.streakDays()` do not exist yet.

---

### Task 2: Backend Implementation

**Files:**
- Modify: `backend/src/main/java/com/yantu/plan/vo/PlanResponse.java`
- Modify: `backend/src/main/java/com/yantu/plan/service/PlanService.java`
- Modify: `backend/src/main/java/com/yantu/plan/controller/PlanController.java`
- Delete: `backend/src/main/java/com/yantu/plan/dto/PlanStatusRequest.java`

- [x] **Step 1: Add computed fields to PlanResponse**

Change the record to:

```java
public record PlanResponse(Long id, String title, String subject, Integer dailyTargetMinutes,
                           String status, String todayStatus, String remark, Integer completedMinutes,
                           Integer todayCompletedMinutes, Integer progressPercent, Integer streakDays) {
}
```

- [x] **Step 2: Replace PlanService summary calculation**

Use a summary that records total minutes and per-day minutes:

```java
private int minutesOn(LocalDate date) {
    return minutesByDate.getOrDefault(date, 0);
}

private void add(LocalDate date, int minutes) {
    completedMinutes += minutes;
    minutesByDate.merge(date, minutes, Integer::sum);
}
```

Then compute:

```java
private String todayStatus(StudyPlan plan, MinuteSummary minutes) {
    return minutes.minutesOn(LocalDate.now()) >= plan.getDailyTargetMinutes() ? "COMPLETED" : "IN_PROGRESS";
}

private int streakDays(StudyPlan plan, MinuteSummary minutes) {
    int targetMinutes = plan.getDailyTargetMinutes();
    if (targetMinutes <= 0) {
        return 0;
    }
    LocalDate today = LocalDate.now();
    LocalDate cursor = minutes.minutesOn(today) >= targetMinutes ? today : today.minusDays(1);
    int streak = 0;
    while (minutes.minutesOn(cursor) >= targetMinutes) {
        streak++;
        cursor = cursor.minusDays(1);
    }
    return streak;
}
```

`toResponse` must populate `todayStatus` and `streakDays`.

- [x] **Step 3: Remove manual status mutation**

Delete `PlanService.updateStatus(...)`, remove `PlanStatusRequest` import from `PlanService`, remove `@PatchMapping("/{id}/status")` from `PlanController`, and delete `PlanStatusRequest.java`.

- [x] **Step 4: Run backend plan tests and verify GREEN**

Run:

```powershell
$env:JAVA_HOME='D:\Java\jdk17'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn -f backend/pom.xml -Dtest=PlanServiceTest test
```

Expected: `PlanServiceTest` passes.

---

### Task 3: Frontend Plan Page

**Files:**
- Modify: `frontend/src/api/plans.ts`
- Modify: `frontend/src/views/plan/PlanListView.vue`

- [x] **Step 1: Update frontend Plan type and API functions**

In `frontend/src/api/plans.ts`, change the interface and remove `updatePlanStatus`. Keep `PlanQuery.status`
because non-plan-page callers, such as the Pomodoro page, still use it to query active plans:

```ts
export interface Plan {
  id: number
  title: string
  subject: string
  dailyTargetMinutes: number
  status: string
  todayStatus: 'IN_PROGRESS' | 'COMPLETED'
  remark?: string
  completedMinutes: number
  todayCompletedMinutes: number
  progressPercent: number
  streakDays: number
}

export interface PlanQuery {
  page?: number
  size?: number
  status?: string
  subject?: string
}
```

- [x] **Step 2: Remove status filter and manual completion button**

In `PlanListView.vue`:

- Remove the “状态” `<el-form-item>`.
- Remove `updatePlanStatus` from imports.
- Remove `changeStatus`.
- Change the operation column width from `240` to `150`.
- Keep only “编辑 / 删除” buttons.

- [x] **Step 3: Display computed today status and streak**

Add a streak column and use computed today status:

```vue
<el-table-column prop="todayStatus" label="今日状态" width="110">
  <template #default="{ row }">
    <el-tag :type="todayStatusType(row.todayStatus)">{{ todayStatusText(row.todayStatus) }}</el-tag>
  </template>
</el-table-column>
<el-table-column prop="streakDays" label="连续达标" width="100">
  <template #default="{ row }">{{ row.streakDays }} 天</template>
</el-table-column>
```

Replace status helper functions with:

```ts
function todayStatusType(status: Plan['todayStatus']) {
  return status === 'COMPLETED' ? 'success' : 'info'
}

function todayStatusText(status: Plan['todayStatus']) {
  return status === 'COMPLETED' ? '今日已完成' : '今日进行中'
}
```

- [x] **Step 4: Improve delete confirmation copy**

Use:

```ts
await ElMessageBox.confirm(
  `确定删除计划「${row.title}」吗？已有学习记录会保留，但会解除与该计划的关联。`,
  '提示',
  { type: 'warning' }
)
```

---

### Task 4: Documentation

**Files:**
- Modify: `docs/springboot-vue3-api.md`
- Modify: `docs/研途助手_需求与技术设计说明书_SpringBoot_Vue3.md`

- [x] **Step 1: Update API document**

Remove `PATCH /api/plans/{id}/status` from the implemented interface list. In the `GET /api/plans` response example, add:

```json
"todayStatus": "COMPLETED",
"streakDays": 3
```

Document:

```markdown
`todayStatus` 由后端按今天该计划 `COMPLETED` 学习记录自动计算，取值为
`IN_PROGRESS` / `COMPLETED`。`streakDays` 从最近应完成日向前统计连续达标天数；
若今天未达标，则从昨天开始统计，避免当天尚未学习时清零历史连续记录。
```

- [x] **Step 2: Update requirements document**

In section `3.2 学习计划`, replace manual status filtering language with:

```markdown
计划状态由每日完成情况自动计算；用户不手动标记完成、暂停或恢复。
连续达标天数按计划每日目标和已完成学习记录计算。
```

---

### Task 5: Final Verification

**Files:**
- All modified files

- [x] **Step 1: Run full backend test suite**

Run:

```powershell
$env:JAVA_HOME='D:\Java\jdk17'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
mvn -f backend/pom.xml test
```

Expected: exit code 0.

- [x] **Step 2: Run frontend production build**

Run:

```powershell
cd frontend
npm run build
```

Expected: `vue-tsc --noEmit && vite build` exits 0.

- [x] **Step 3: Inspect git diff**

Run:

```powershell
git diff --stat
git diff -- backend/src/main/java/com/yantu/plan frontend/src/api/plans.ts frontend/src/views/plan/PlanListView.vue docs/springboot-vue3-api.md
```

Expected: diff only contains automatic daily plan status changes and matching docs.
