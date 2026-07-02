<template>
  <div class="message-content" v-html="rendered"></div>
</template>

<script setup lang="ts">
import { computed } from 'vue'

const props = defineProps<{ content: string }>()

function basicMarkdown(text: string): string {
  return text
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/\*\*(.+?)\*\*/g, '<strong>$1</strong>')
    .replace(/`([^`]+)`/g, '<code>$1</code>')
    .replace(/\n/g, '<br>')
}

const rendered = computed(() => basicMarkdown(props.content))
</script>

<style scoped>
.message-content {
  white-space: pre-wrap;
  word-break: break-word;
  color: var(--ink);
  line-height: 1.65;
}
.message-content :deep(strong) { font-weight: 600; }
.message-content :deep(code) {
  background: var(--surface-2);
  padding: 1px 4px;
  border-radius: 3px;
  font-size: 0.9em;
}
</style>
