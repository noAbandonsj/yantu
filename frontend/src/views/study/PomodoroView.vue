<template>
  <div class="page">
    <PageHeader title="番茄钟" subtitle="专注一段，丈量今日的努力" />
    <el-card shadow="never">

    <div v-if="running" class="timer-running">
      <div class="timer-display">{{ display }}</div>
      <div class="timer-meta">科目：{{ running.subject }} · 计划 {{ running.plannedMinutes }} 分钟</div>
      <div class="timer-actions">
        <el-button type="success" :loading="completing" @click="complete">完成</el-button>
        <el-button :loading="cancelling" @click="cancel">取消</el-button>
      </div>
    </div>

    <div v-else class="timer-start">
      <el-form :model="startForm" label-width="100px" style="max-width: 420px">
        <el-form-item label="科目">
          <el-input v-model="startForm.subject" placeholder="例如：数学" />
        </el-form-item>
        <el-form-item label="计划时长">
          <el-input-number v-model="startForm.plannedMinutes" :min="1" :max="180" />
          <span class="unit">分钟</span>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="starting" @click="start">开始番茄钟</el-button>
        </el-form-item>
      </el-form>
    </div>
  </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getRunning, startTimer, completeTimer, cancelTimer, type StudyRecord } from '../../api/study'
import PageHeader from '../../components/PageHeader.vue'

const running = ref<StudyRecord | null>(null)
const starting = ref(false)
const completing = ref(false)
const cancelling = ref(false)
const remaining = ref(0)
let tickHandle: ReturnType<typeof setInterval> | null = null

const startForm = reactive({ subject: '', plannedMinutes: 25 })

const display = computed(() => {
  const m = Math.floor(remaining.value / 60)
  const s = remaining.value % 60
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
})

function recompute() {
  if (!running.value) return
  // Compute remaining seconds from the server start time so the timer stays
  // correct across reloads, per the migration plan.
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

async function start() {
  if (!startForm.subject) {
    ElMessage.warning('请输入科目')
    return
  }
  starting.value = true
  try {
    running.value = await startTimer({ subject: startForm.subject, plannedMinutes: startForm.plannedMinutes })
    recompute()
    startTick()
    ElMessage.success('番茄钟已开始')
  } catch (err: unknown) {
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || '启动失败'
    ElMessage.error(message)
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
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || '完成失败'
    ElMessage.error(message)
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

onMounted(loadRunning)
onUnmounted(stopTick)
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
.timer-actions { display: flex; gap: 12px; justify-content: center; }
.timer-start { padding: 20px 0; }
.unit { margin-left: 8px; color: var(--ink-faint); }
</style>
