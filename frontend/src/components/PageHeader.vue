<template>
  <header class="page-header">
    <div class="page-header__title">
      <h1 class="page-header__name t-display">{{ title }}</h1>
      <p v-if="subtitle" class="page-header__sub">{{ subtitle }}</p>
    </div>
    <div v-if="$slots.actions" class="page-header__actions">
      <slot name="actions" />
    </div>
  </header>
</template>

<script setup lang="ts">
/**
 * PageHeader — shared eyebrow + serif title + optional actions slot.
 * Gives every view a consistent top register so content reads as one product.
 */
defineProps<{ title: string; subtitle?: string }>()
</script>

<style scoped>
.page-header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 20px;
}
.page-header__title {
  min-width: 0;
}
.page-header__name {
  margin: 0;
  font-size: 28px;
  line-height: var(--lh-tight);
  font-weight: 600;
  letter-spacing: -0.005em;
}
.page-header__sub {
  margin: 4px 0 0;
  color: var(--ink-faint);
  font-size: var(--fs-sm);
}
.page-header__actions {
  display: flex;
  gap: 10px;
  flex: none;
}
@media (max-width: 720px) {
  .page-header {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
