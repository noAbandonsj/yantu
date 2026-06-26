<template>
  <el-drawer
    v-model="visible"
    title="主题与外观"
    direction="rtl"
    size="340px"
  >
    <div class="theme-drawer">
      <section class="theme-section">
        <div class="theme-section__head">
          <span class="t-eyebrow">主题</span>
          <span class="theme-section__note">选择界面外观</span>
        </div>
        <div class="theme-list">
          <button
            v-for="t in theme.themes"
            :key="t.id"
            type="button"
            class="theme-option"
            :class="{ 'theme-option--active': theme.current === t.id }"
            @click="choose(t.id)"
          >
            <span class="theme-swatch" :class="`theme-swatch--${t.id}`">
              <span class="theme-swatch__bar" />
              <span class="theme-swatch__dot" />
            </span>
            <span class="theme-option__text">
              <span class="theme-option__name">{{ t.name }}</span>
              <span class="theme-option__desc">{{ t.desc }}</span>
            </span>
            <SealMark
              v-if="theme.current === t.id"
              :size="22"
              text="选"
              tone="cinnabar"
              stamped
            />
          </button>
        </div>
      </section>

      <el-divider>更多外观设置</el-divider>
      <p class="theme-placeholder">
        预留入口：字号、紧凑度、强调色等外观偏好将在此处扩展。
        当前主题由全局 token 系统驱动，新增主题只需在
        <code>stores/theme.ts</code> 与 <code>styles/tokens.css</code> 中各加一项。
      </p>
    </div>
  </el-drawer>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useThemeStore, type ThemeName } from '../stores/theme'
import SealMark from './SealMark.vue'

/**
 * ThemeDrawer — the reserved entry point for multi-theme switching and future
 * appearance settings. Opened from the header ⚙ button in MainLayout.
 */
const props = defineProps<{ modelValue: boolean }>()
const emit = defineEmits<{ (e: 'update:modelValue', v: boolean): void }>()

const theme = useThemeStore()
const visible = computed({
  get: () => props.modelValue,
  set: (v) => emit('update:modelValue', v)
})

function choose(id: ThemeName) {
  theme.setTheme(id)
}
</script>

<style scoped>
.theme-drawer {
  padding: 4px 0 8px;
}
.theme-section__head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 12px;
}
.theme-section__note {
  font-size: var(--fs-xs);
  color: var(--ink-faint);
}
.theme-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.theme-option {
  display: flex;
  align-items: center;
  gap: 14px;
  width: 100%;
  padding: 12px;
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  background: var(--surface);
  cursor: pointer;
  text-align: left;
  transition: border-color 0.15s ease, box-shadow 0.15s ease;
}
.theme-option:hover {
  border-color: var(--ink-ghost);
}
.theme-option--active {
  border-color: var(--cinnabar);
  box-shadow: 0 0 0 1px var(--cinnabar) inset;
}
.theme-swatch {
  width: 44px;
  height: 44px;
  border-radius: var(--radius);
  border: 1px solid var(--line);
  position: relative;
  flex: none;
  overflow: hidden;
}
.theme-swatch--ink {
  background: #f1efe9;
}
.theme-swatch--night {
  background: #16140f;
}
.theme-swatch--grid {
  background: #f3f5f7;
  background-image:
    linear-gradient(to right, rgba(80, 110, 140, 0.16) 1px, transparent 1px),
    linear-gradient(to bottom, rgba(80, 110, 140, 0.16) 1px, transparent 1px);
  background-size: 11px 11px;
}
.theme-swatch--sakura {
  background: #f7f1f0;
}
.theme-swatch__bar {
  position: absolute;
  left: 0;
  bottom: 0;
  width: 100%;
  height: 12px;
  background: #b83a2b;
}
.theme-swatch--night .theme-swatch__bar {
  background: #d9543f;
}
.theme-swatch--grid .theme-swatch__bar {
  background: #2a648f;
}
.theme-swatch--sakura .theme-swatch__bar {
  background: #a83d52;
}
.theme-swatch__dot {
  position: absolute;
  top: 8px;
  right: 8px;
  width: 10px;
  height: 10px;
  border-radius: 2px;
  background: #2f5d50;
}
.theme-swatch--night .theme-swatch__dot {
  background: #4e9e89;
}
.theme-swatch--grid .theme-swatch__dot {
  background: #2f7d62;
}
.theme-swatch--sakura .theme-swatch__dot {
  background: #6f8f6a;
}
.theme-option__text {
  display: flex;
  flex-direction: column;
  gap: 2px;
  flex: 1;
  min-width: 0;
}
.theme-option__name {
  font-weight: 600;
  color: var(--ink);
}
.theme-option__desc {
  font-size: var(--fs-xs);
  color: var(--ink-faint);
}
.theme-placeholder {
  font-size: var(--fs-sm);
  color: var(--ink-faint);
  line-height: var(--lh-base);
  margin: 0;
}
.theme-placeholder code {
  font-family: var(--font-mono);
  font-size: var(--fs-xs);
  background: var(--surface-2);
  padding: 1px 5px;
  border-radius: 3px;
  color: var(--cinnabar);
}
</style>
