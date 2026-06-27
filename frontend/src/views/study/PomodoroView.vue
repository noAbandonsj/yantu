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
          <el-select v-model="startForm.subject" filterable allow-create placeholder="例如：数学">
            <el-option v-for="subject in settings.subjects" :key="subject" :label="subject" :value="subject" />
          </el-select>
        </el-form-item>
        <el-form-item label="计划时长">
          <el-input-number v-model="startForm.plannedMinutes" :min="1" :max="180" />
          <span class="unit">分钟</span>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="starting" @click="onStart">开始番茄钟</el-button>
        </el-form-item>
      </el-form>
    </div>
  </el-card>
  </div>
</template>

<script setup lang="ts">
import { reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { usePomodoro } from '../../composables/usePomodoro'
import PageHeader from '../../components/PageHeader.vue'
import { useSettingsStore } from '../../stores/settings'

const {
  running, display, starting, completing, cancelling,
  start, complete, cancel,
} = usePomodoro()
const settings = useSettingsStore()

// 表单状态仅本页需要，保留在本地。
const startForm = reactive({ subject: '', plannedMinutes: 25 })

onMounted(async () => {
  if (!settings.loaded) await settings.load()
  if (!startForm.subject) startForm.subject = settings.defaultSubject || ''
  startForm.plannedMinutes = settings.defaultPomodoroMinutes || 25
})

function onStart() {
  if (!startForm.subject) {
    ElMessage.warning('请输入科目')
    return
  }
  start({ subject: startForm.subject, plannedMinutes: startForm.plannedMinutes })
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
.timer-actions { display: flex; gap: 12px; justify-content: center; }
.timer-start { padding: 20px 0; }
.unit { margin-left: 8px; color: var(--ink-faint); }
</style>
