import { watch, nextTick } from 'vue'
import { useThemeStore } from '../stores/theme'

/**
 * Read the active theme's tokens at call time so ECharts charts follow the
 * active theme. Use inside a re-render after data loads or after a theme swap.
 */
export function chartTheme() {
  const css = (name: string) =>
    getComputedStyle(document.documentElement).getPropertyValue(name).trim()

  return {
    ink: css('--ink'),
    inkSoft: css('--ink-soft'),
    inkFaint: css('--ink-faint'),
    line: css('--line'),
    paper: css('--surface'),
    cinnabar: css('--cinnabar'),
    lamp: css('--lamp'),
    gold: css('--gold'),
    inkBlue: css('--ink-blue'),
    palette: [
      css('--cinnabar'),
      css('--lamp'),
      css('--gold'),
      css('--ink-blue'),
      css('--cinnabar-deep')
    ]
  }
}

/**
 * Re-run a chart render whenever the theme changes. Pass the function that
 * (re)draws all charts in the view.
 */
export function useChartTheme(rerender: () => void) {
  const theme = useThemeStore()
  watch(
    () => theme.current,
    () => nextTick(rerender)
  )
}
