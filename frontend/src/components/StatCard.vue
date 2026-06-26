<template>
  <div class="stat-card" :class="{ 'stat-card--accent': accent }">
    <div class="stat-card__label">{{ label }}</div>
    <div class="stat-card__value">
      <span class="stat-card__num t-mono">{{ value }}</span>
      <span v-if="unit" class="stat-card__unit">{{ unit }}</span>
    </div>
    <div v-if="hint" class="stat-card__hint">{{ hint }}</div>
  </div>
</template>

<script setup lang="ts">
/**
 * StatCard — the supporting stat tile. The mono numeral + small label is the
 * "logbook" register used across dashboard / statistics / admin overview.
 * Use `accent` for the single hero stat on a page.
 */
defineProps<{
  label: string
  value: string | number
  unit?: string
  hint?: string
  accent?: boolean
}>()
</script>

<style scoped>
.stat-card {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  padding: 18px 20px;
  box-shadow: var(--shadow-sm);
  transition: box-shadow 0.2s ease, border-color 0.2s ease;
}
.stat-card:hover {
  box-shadow: var(--shadow);
  border-color: var(--line);
}
.stat-card--accent {
  border-left: 3px solid var(--cinnabar);
  padding-left: 18px;
}
.stat-card__label {
  font-size: var(--fs-xs);
  letter-spacing: 0.12em;
  color: var(--ink-faint);
}
.stat-card__value {
  margin-top: 8px;
  display: flex;
  align-items: baseline;
  gap: 6px;
}
.stat-card__num {
  font-size: var(--fs-stat);
  font-weight: 700;
  color: var(--ink);
  line-height: 1;
}
.stat-card--accent .stat-card__num {
  color: var(--cinnabar);
}
.stat-card__unit {
  font-size: var(--fs-sm);
  color: var(--ink-faint);
}
.stat-card__hint {
  margin-top: 6px;
  font-size: var(--fs-xs);
  color: var(--ink-faint);
}
</style>
