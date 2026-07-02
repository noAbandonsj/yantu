<template>
  <div v-if="thinking" class="thinking-block">
    <div class="thinking-block__header" @click="toggle" role="button" tabindex="0"
         @keydown.enter.prevent="toggle" @keydown.space.prevent="toggle">
      <el-icon class="thinking-block__icon"><ChatDotRound /></el-icon>
      <span class="thinking-block__label">思考过程</span>
      <span v-if="thinking.durationMs != null" class="thinking-block__time">
        用时 {{ formatDuration(thinking.durationMs) }}
      </span>
      <el-icon class="thinking-block__toggle">
        <ArrowRight v-if="collapsed" />
        <ArrowDown v-else />
      </el-icon>
    </div>
    <div v-show="!collapsed" class="thinking-block__body">
      {{ thinking.text }}
      <span v-if="thinking.durationMs == null" class="thinking-block__cursor">|</span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, watch } from 'vue'
import { ArrowDown, ArrowRight, ChatDotRound } from '@element-plus/icons-vue'

const props = defineProps<{
  thinking?: { text: string; durationMs?: number; collapsed: boolean }
}>()

const collapsed = ref(props.thinking?.collapsed ?? false)

watch(() => props.thinking?.durationMs, (done) => {
  if (done != null && (props.thinking?.text.length ?? 0) > 500) {
    collapsed.value = true
  }
})

function toggle() {
  collapsed.value = !collapsed.value
  localStorage.setItem('ai-thinking-collapsed', String(collapsed.value))
}

function formatDuration(ms: number): string {
  if (ms < 1000) return `${ms}ms`
  return `${(ms / 1000).toFixed(1)}s`
}
</script>

<style scoped>
.thinking-block {
  margin-bottom: 8px;
  border: 1px solid var(--line);
  border-radius: 8px;
  overflow: hidden;
}
.thinking-block__header {
  display: flex;
  align-items: center;
  gap: 6px;
  padding: 6px 10px;
  background: var(--surface-2);
  cursor: pointer;
  user-select: none;
  font-size: var(--fs-xs);
}
.thinking-block__header:hover { background: var(--surface); }
.thinking-block__icon { font-size: 14px; }
.thinking-block__label { font-weight: 600; color: #7c3aed; }
.thinking-block__time { color: var(--ink-faint); }
.thinking-block__toggle { margin-left: auto; color: var(--ink-faint); }
.thinking-block__body {
  padding: 8px 12px;
  font-size: var(--fs-sm);
  color: #5b21b6;
  background: #f5f3ff;
  line-height: 1.7;
  white-space: pre-wrap;
  word-break: break-word;
}
.thinking-block__cursor {
  display: inline-block;
  animation: blink 1s step-end infinite;
  color: #7c3aed;
  font-weight: bold;
}
@keyframes blink {
  50% { opacity: 0; }
}
</style>
