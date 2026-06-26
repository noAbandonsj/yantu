import { defineStore } from 'pinia'
import { ref, computed } from 'vue'

/**
 * Theme store — the single entry point for multi-theme switching.
 *
 * Themes are driven entirely by CSS variables keyed on `[data-theme]` (see
 * styles/tokens.css), so adding a new theme later means: (1) add a block in
 * tokens.css, (2) add an entry to `themes` here. No other wiring needed.
 */

export type ThemeName = 'ink' | 'night' | 'grid' | 'sakura'

export interface ThemeOption {
  id: ThemeName
  name: string
  desc: string
  dark: boolean
}

const STORAGE_KEY = 'yantu-theme'

export const useThemeStore = defineStore('theme', () => {
  const themes: ThemeOption[] = [
    { id: 'ink', name: '墨韵·朱砂', desc: '宣纸底 · 朱砂印 · 浅色', dark: false },
    { id: 'night', name: '夜读', desc: '夜色墨黑 · 暖光 · 深色', dark: true },
    { id: 'grid', name: '方眼', desc: '方格草纸 · 中性笔蓝 · 冷色', dark: false },
    { id: 'sakura', name: '樱', desc: '樱色纸 · 梅色印 · 暖粉浅色', dark: false }
  ]

  const stored = (localStorage.getItem(STORAGE_KEY) as ThemeName | null) ?? 'ink'
  const current = ref<ThemeName>(themes.some((t) => t.id === stored) ? stored : 'ink')

  function apply(t: ThemeName) {
    const opt = themes.find((x) => x.id === t)
    document.documentElement.dataset.theme = t
    // Keep color-scheme in sync so native controls (scrollbars, date pickers)
    // match the active theme.
    document.documentElement.style.colorScheme = opt?.dark ? 'dark' : 'light'
  }

  function setTheme(t: ThemeName) {
    current.value = t
    localStorage.setItem(STORAGE_KEY, t)
    apply(t)
  }

  const isDark = computed(() => themes.find((t) => t.id === current.value)?.dark ?? false)

  // Apply on first use so the store is the single source of truth at runtime.
  apply(current.value)

  return { current, themes, isDark, setTheme }
})
