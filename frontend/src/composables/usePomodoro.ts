import { ref, computed } from 'vue'
import { ElMessage } from 'element-plus'
import {
  getRunning, startTimer, completeTimer, cancelTimer,
  pauseTimer, resumeTimer,
  type StudyRecord, type TimerStartRequest
} from '../api/study'

// 模块级单例状态：所有调用者共享同一份，避免重复轮询与状态不一致。
const running = ref<StudyRecord | null>(null)
const remaining = ref(0)
const starting = ref(false)
const completing = ref(false)
const cancelling = ref(false)
const pausing = ref(false)
const resuming = ref(false)
let tickHandle: ReturnType<typeof setInterval> | null = null

const display = computed(() => {
  const m = Math.floor(remaining.value / 60)
  const s = remaining.value % 60
  return `${String(m).padStart(2, '0')}:${String(s).padStart(2, '0')}`
})

const isActive = computed(() => running.value != null)
const paused = computed(() => running.value?.pausedAt != null)

function errMsg(err: unknown, fallback: string) {
  return (err as { response?: { data?: { message?: string } } })?.response?.data?.message || fallback
}

// 按服务器 startTime 与暂停状态计算剩余，保证刷新与暂停后依然正确。
function recompute() {
  if (!running.value) return
  const wall = Math.floor((Date.now() - Date.parse(running.value.startTime)) / 1000)
  const pausedSeconds = running.value.pausedSeconds ?? 0
  const currentPause = running.value.pausedAt
    ? Math.floor((Date.now() - Date.parse(running.value.pausedAt)) / 1000)
    : 0
  const focused = Math.max(0, wall - pausedSeconds - currentPause)
  const total = (running.value.plannedMinutes ?? 0) * 60
  remaining.value = Math.max(0, total - focused)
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
      if (!running.value.pausedAt) startTick()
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

async function pause() {
  if (!running.value || running.value.pausedAt) return
  pausing.value = true
  try {
    running.value = await pauseTimer(running.value.id)
    recompute()
    stopTick()
    ElMessage.success('已暂停')
  } catch (err: unknown) {
    ElMessage.error(errMsg(err, '暂停失败'))
  } finally {
    pausing.value = false
  }
}

async function resume() {
  if (!running.value || !running.value.pausedAt) return
  resuming.value = true
  try {
    running.value = await resumeTimer(running.value.id)
    recompute()
    startTick()
    ElMessage.success('已继续')
  } catch (err: unknown) {
    ElMessage.error(errMsg(err, '继续失败'))
  } finally {
    resuming.value = false
  }
}

export function usePomodoro() {
  return {
    running, remaining, display, isActive, paused,
    starting, completing, cancelling, pausing, resuming,
    start, complete, cancel, pause, resume,
    loadRunning, stopTick,
  }
}
