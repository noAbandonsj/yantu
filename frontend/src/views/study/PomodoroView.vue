<template>
  <div class="page">
    <PageHeader title="番茄钟" subtitle="专注一段，丈量今日的努力" />
    <el-card shadow="never">

    <div v-if="running" class="timer-running">
      <div class="timer-display">{{ display }}</div>
      <div class="timer-meta">
        科目：{{ running.subject }} · 计划 {{ running.plannedMinutes }} 分钟
        <span v-if="paused" class="paused-tag">已暂停</span>
      </div>
      <div class="timer-actions">
        <el-button v-if="paused" type="primary" :loading="resuming" @click="resume">
          <el-icon><VideoPlay /></el-icon>
          <span>继续</span>
        </el-button>
        <el-button v-else type="warning" :loading="pausing" @click="pause">
          <el-icon><VideoPause /></el-icon>
          <span>暂停</span>
        </el-button>
        <el-button type="success" :loading="completing" :disabled="paused" @click="complete">
          <el-icon><Check /></el-icon>
          <span>完成</span>
        </el-button>
        <el-button :loading="cancelling" @click="cancel">
          <el-icon><Close /></el-icon>
          <span>取消</span>
        </el-button>
      </div>
    </div>

    <div v-else class="timer-start">
      <el-form :model="startForm" label-width="100px" style="max-width: 420px">
        <el-form-item label="学习计划">
          <el-select
            v-model="startForm.planId"
            clearable
            filterable
            placeholder="可选择进行中的计划"
            @change="onPlanChange"
          >
            <el-option
              v-for="plan in activePlans"
              :key="plan.id"
              :label="`${plan.title}（${plan.subject}）`"
              :value="plan.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="科目">
          <el-select v-model="startForm.subject" filterable allow-create placeholder="例如：数学" :disabled="startForm.planId != null">
            <el-option v-for="subject in settings.subjects" :key="subject" :label="subject" :value="subject" />
          </el-select>
        </el-form-item>
        <el-form-item label="计划时长">
          <el-input-number v-model="startForm.plannedMinutes" :min="1" :max="180" />
          <span class="unit">分钟</span>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="starting" @click="onStart">
            <el-icon><VideoPlay /></el-icon>
            <span>开始番茄钟</span>
          </el-button>
        </el-form-item>
      </el-form>
    </div>
  </el-card>
  </div>
</template>

<script setup lang="ts">
import { reactive, ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Check, Close, VideoPlay, VideoPause } from '@element-plus/icons-vue'
import { usePomodoro } from '../../composables/usePomodoro'
import PageHeader from '../../components/PageHeader.vue'
import { useSettingsStore } from '../../stores/settings'
import { listPlans, type Plan } from '../../api/plans'

const {
  running, display, paused, starting, completing, cancelling, pausing, resuming,
  start, complete, cancel, pause, resume,
} = usePomodoro()
const settings = useSettingsStore()
const activePlans = ref<Plan[]>([])

// 表单状态仅本页需要，保留在本地。
const startForm = reactive<{ planId: number | null; subject: string; plannedMinutes: number }>({
  planId: null,
  subject: '',
  plannedMinutes: 25
})

onMounted(async () => {
  if (!settings.loaded) await settings.load()
  await loadActivePlans()
  if (!startForm.subject) startForm.subject = settings.defaultSubject || ''
  startForm.plannedMinutes = settings.defaultPomodoroMinutes || 25
})

async function loadActivePlans() {
  try {
    const page = await listPlans({ page: 1, size: 100, status: 'ACTIVE' })
    activePlans.value = page.records
  } catch (err: unknown) {
    ElMessage.error('加载学习计划失败')
  }
}

function onPlanChange(planId: number | null) {
  const plan = activePlans.value.find((item) => item.id === planId)
  if (!plan) return
  startForm.subject = plan.subject
  startForm.plannedMinutes = Math.min(plan.dailyTargetMinutes, 180)
}

function onStart() {
  if (!startForm.subject) {
    ElMessage.warning('请输入科目')
    return
  }
  start({ planId: startForm.planId, subject: startForm.subject, plannedMinutes: startForm.plannedMinutes })
}
</script>

<style scoped>
.page { max-width: 720px; }
.timer-running { text-align: center; padding: 28px 0 12px; }
.timer-display {
  font-size: 72px;
  font-weight: 700;
  color: var(--cinnabar);
  font-variant-numeric: tabular-nums;
  font-family: var(--font-mono);
  line-height: 1;
  letter-spacing: 0.02em;
}
.timer-meta { color: var(--ink-faint); margin: 14px 0 28px; font-size: var(--fs-sm); }
.paused-tag {
  display: inline-block;
  margin-left: 10px;
  padding: 2px 8px;
  border-radius: var(--radius-pill);
  background: var(--warning-bg, #fff3e0);
  color: var(--warning-text, #d97706);
  font-size: 12px;
  font-weight: 600;
}
.timer-actions { display: flex; gap: 12px; justify-content: center; }
.timer-start { padding: 20px 0; }
.unit { margin-left: 8px; color: var(--ink-faint); }
</style>
