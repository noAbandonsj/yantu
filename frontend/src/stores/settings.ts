import { defineStore } from 'pinia'
import { computed, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { defaultSettings, getSettings, saveSettings, type SystemSettings } from '../api/settings'
import { useThemeStore } from './theme'

export const useSettingsStore = defineStore('settings', () => {
  const loaded = ref(false)
  const loading = ref(false)
  const saving = ref(false)
  const settings = ref<SystemSettings>({ ...defaultSettings, subjects: [...defaultSettings.subjects] })
  let loadPromise: Promise<void> | null = null

  const subjects = computed(() => settings.value.subjects)
  const defaultSubject = computed(() => settings.value.defaultSubject)
  const defaultPomodoroMinutes = computed(() => settings.value.defaultPomodoroMinutes)
  const aiWrongQuestionSaveMode = computed(() => settings.value.aiWrongQuestionSaveMode)

  function apply(next: SystemSettings) {
    settings.value = { ...next, subjects: [...next.subjects] }
    useThemeStore().setTheme(next.theme)
  }

  async function load() {
    if (loaded.value) return
    if (loadPromise) return loadPromise
    loadPromise = (async () => {
      loading.value = true
      try {
        const data = await getSettings()
        apply(data)
        loaded.value = true
      } catch {
        ElMessage.error('系统设置加载失败')
      } finally {
        loading.value = false
        loadPromise = null
      }
    })()
    return loadPromise
  }

  async function save(next: SystemSettings) {
    saving.value = true
    try {
      const data = await saveSettings(next)
      apply(data)
      loaded.value = true
      ElMessage.success('系统设置已保存')
      return data
    } catch (err: unknown) {
      const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || '系统设置保存失败'
      ElMessage.error(message)
      throw err
    } finally {
      saving.value = false
    }
  }

  return {
    loaded,
    loading,
    saving,
    settings,
    subjects,
    defaultSubject,
    defaultPomodoroMinutes,
    aiWrongQuestionSaveMode,
    load,
    save,
    apply
  }
})
