<template>
  <span
    class="seal"
    :class="[`seal--${tone}`, { 'seal--stamped': stamped }]"
    :style="{ width: size + 'px', height: size + 'px', fontSize: size * 0.52 + 'px' }"
    role="img"
    :aria-label="ariaLabel || `印章 ${text}`"
  >
    <span class="seal__face">{{ text }}</span>
  </span>
</template>

<script setup lang="ts">
/**
 * SealMark — the cinnabar 印章, the page's signature element.
 * Used as the logo mark and as the "stamped = done" indicator on completed
 * check-ins and plans. The stamped variant tilts slightly, like a real seal
 * pressed by hand.
 */
withDefaults(
  defineProps<{
    text?: string
    size?: number
    tone?: 'cinnabar' | 'lamp' | 'gold'
    stamped?: boolean
    ariaLabel?: string
  }>(),
  {
    text: '研',
    size: 36,
    tone: 'cinnabar',
    stamped: false,
    ariaLabel: ''
  }
)
</script>

<style scoped>
.seal {
  position: relative;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  border-radius: 18%;
  font-family: var(--font-display, 'Noto Serif SC', serif);
  font-weight: 900;
  line-height: 1;
  flex: none;
  /* Ink-edge texture: faint gaps so it reads as stamped, not printed. */
  background-image:
    radial-gradient(circle at 18% 22%, transparent 8%, var(--seal-bg) 9%),
    radial-gradient(circle at 82% 30%, transparent 6%, var(--seal-bg) 7%),
    radial-gradient(circle at 30% 78%, transparent 7%, var(--seal-bg) 8%),
    radial-gradient(circle at 72% 82%, transparent 5%, var(--seal-bg) 6%);
  box-shadow:
    inset 0 0 0 2px var(--seal-bg),
    inset 0 0 0 3px var(--seal-bg);
  color: var(--seal-fg);
  background-color: var(--seal-bg);
  transition: transform 0.2s ease;
}
.seal__face {
  position: relative;
  z-index: 1;
}
.seal--stamped {
  transform: rotate(-4deg);
}
.seal--cinnabar {
  --seal-bg: var(--cinnabar);
  --seal-fg: #fdf6f0;
}
.seal--lamp {
  --seal-bg: var(--lamp);
  --seal-fg: #f0f6f3;
}
.seal--gold {
  --seal-bg: var(--gold);
  --seal-fg: #fdf6e8;
}
</style>
