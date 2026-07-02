<template>
  <el-popover v-if="isActive" trigger="click" placement="bottom" :width="260">
    <template #reference>
      <span class="pill" :class="{ 'pill--paused': paused }">
        <el-icon class="pill__icon"><Timer /></el-icon>
        <span class="pill__time">{{ display }}</span>
        <span class="pill__subject">{{ running?.subject }}</span>
      </span>
    </template>
    <div class="pom-pop">
      <div class="pom-pop__time">{{ display }}</div>
      <div class="pom-pop__meta">
        科目：{{ running?.subject }} · 计划 {{ running?.plannedMinutes }} 分钟
        <span v-if="paused" class="paused-tag">已暂停</span>
      </div>
      <div class="pom-pop__actions">
        <el-button v-if="paused" type="primary" size="small" :loading="resuming" @click="resume">
          <el-icon><VideoPlay /></el-icon>
          <span>继续</span>
        </el-button>
        <el-button v-else type="warning" size="small" :loading="pausing" @click="pause">
          <el-icon><VideoPause /></el-icon>
          <span>暂停</span>
        </el-button>
        <el-button type="success" size="small" :loading="completing" :disabled="paused" @click="complete">
          <el-icon><Check /></el-icon>
          <span>完成</span>
        </el-button>
        <el-button size="small" :loading="cancelling" @click="cancel">
          <el-icon><Close /></el-icon>
          <span>取消</span>
        </el-button>
      </div>
    </div>
  </el-popover>
</template>

<script setup lang="ts">
import { Timer, Check, Close, VideoPlay, VideoPause } from '@element-plus/icons-vue'
import { usePomodoro } from '../composables/usePomodoro'

const {
  running, display, isActive, paused,
  completing, cancelling, pausing, resuming,
  complete, cancel, pause, resume,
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
.pill--paused {
  color: var(--warning-text, #d97706);
  border-color: var(--warning-text, #d97706);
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
.paused-tag {
  display: inline-block;
  margin-left: 8px;
  padding: 1px 7px;
  border-radius: var(--radius-pill);
  background: var(--warning-bg, #fff3e0);
  color: var(--warning-text, #d97706);
  font-size: 11px;
  font-weight: 600;
}
.pom-pop__actions { display: flex; gap: 8px; justify-content: center; flex-wrap: wrap; }
</style>
