<template>
  <div class="tool-card" :class="`tool-card--${toolCall.status}`">
    <div class="tool-card__header">
      <span class="tool-card__icon">
        <el-icon v-if="toolCall.status === 'pending'" class="is-loading"><Loading /></el-icon>
        <el-icon v-else-if="toolCall.status === 'success'"><CircleCheck /></el-icon>
        <el-icon v-else><CircleClose /></el-icon>
      </span>
      <span class="tool-card__label">调用工具：{{ toolNameLabel }}</span>
    </div>
    <div class="tool-card__params">
      <span v-for="(value, key) in toolCall.args" :key="key" class="tool-card__param">
        <span class="tool-card__param-key">{{ key }}</span>
        <span class="tool-card__param-value">{{ value }}</span>
      </span>
    </div>
    <div v-if="toolCall.status === 'success'" class="tool-card__result">
      {{ resultSummary }}
    </div>
    <div v-if="toolCall.status === 'error'" class="tool-card__error">
      {{ toolCall.error || '工具执行失败' }}
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { CircleCheck, CircleClose, Loading } from '@element-plus/icons-vue'
import type { ToolCallState } from '../api/ai'

const props = defineProps<{ toolCall: ToolCallState }>()

const toolNameLabel = computed(() => {
  const map: Record<string, string> = {
    create_study_plan: '创建学习计划',
    create_wrong_question: '创建错题'
  }
  return map[props.toolCall.name] || props.toolCall.name
})

const resultSummary = computed(() => {
  if (!props.toolCall.result) return '完成'
  const r = props.toolCall.result as Record<string, unknown>
  return r.title ? `已创建：${r.title}` : '完成'
})
</script>

<style scoped>
.tool-card {
  margin-bottom: 8px;
  border-radius: 8px;
  border: 1px solid #fde68a;
  background: #fefce8;
  padding: 8px 10px;
  font-size: var(--fs-xs);
}
.tool-card--pending {
  opacity: 0.85;
}
.tool-card--success {
  border-color: #bbf7d0;
  background: #f0fdf4;
}
.tool-card--error {
  border-color: #fecaca;
  background: #fef2f2;
}
.tool-card__header {
  display: flex;
  align-items: center;
  gap: 6px;
  font-weight: 600;
  color: #92400e;
  margin-bottom: 4px;
}
.tool-card--success .tool-card__header { color: #166534; }
.tool-card--error .tool-card__header { color: #991b1b; }
.tool-card__icon { font-size: 14px; }
.tool-card__params {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 12px;
}
.tool-card__param { display: inline-flex; gap: 4px; }
.tool-card__param-key { color: var(--ink-faint); }
.tool-card__param-value { color: var(--ink-soft); }
.tool-card__result { color: #166534; margin-top: 4px; }
.tool-card__error { color: #991b1b; margin-top: 4px; }
</style>
