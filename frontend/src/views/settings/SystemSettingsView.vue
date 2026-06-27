<template>
  <div class="page">
    <PageHeader title="系统设置" subtitle="管理科目、音乐、学习偏好和界面外观" />

    <el-card shadow="never" v-loading="settings.loading">
      <el-form label-width="120px">
        <section class="section">
          <div class="section__head">
            <h2>学习科目</h2>
            <el-button size="small" @click="addSubject">新增科目</el-button>
          </div>
          <div class="subject-list">
            <div v-for="(_subject, index) in form.subjects" :key="index" class="subject-row">
              <el-input v-model="form.subjects[index]" maxlength="30" show-word-limit />
              <el-button :disabled="form.subjects.length <= 1" @click="removeSubject(index)">删除</el-button>
            </div>
          </div>
        </section>

        <el-divider />

        <section class="section">
          <div class="section__head"><h2>默认偏好</h2></div>
          <el-form-item label="默认科目">
            <el-select v-model="form.defaultSubject" filterable>
              <el-option v-for="subject in normalizedSubjects" :key="subject" :label="subject" :value="subject" />
            </el-select>
          </el-form-item>
          <el-form-item label="番茄钟时长">
            <el-input-number v-model="form.defaultPomodoroMinutes" :min="1" :max="180" />
            <span class="unit">分钟</span>
          </el-form-item>
        </section>

        <el-divider />

        <section class="section">
          <div class="section__head"><h2>音乐</h2></div>
          <el-form-item label="背景音乐">
            <el-select v-model="form.musicId">
              <el-option v-for="item in musicOptions" :key="item.id" :label="item.name" :value="item.id">
                <span>{{ item.name }}</span>
                <span class="option-desc">{{ item.desc }}</span>
              </el-option>
            </el-select>
          </el-form-item>
          <el-form-item label="进入系统播放">
            <el-switch v-model="form.musicEnabled" :disabled="form.musicId === 'none'" />
          </el-form-item>
          <el-alert
            v-if="musicBlocked"
            type="warning"
            show-icon
            :closable="false"
            title="浏览器阻止了自动播放，请点击右上角耳机按钮播放背景音乐。"
          />
        </section>

        <el-divider />

        <section class="section">
          <div class="section__head"><h2>外观</h2></div>
          <div class="theme-list">
            <button
              v-for="item in theme.themes"
              :key="item.id"
              type="button"
              class="theme-option"
              :class="{ 'theme-option--active': form.theme === item.id }"
              @click="chooseTheme(item.id)"
            >
              <span class="theme-option__name">{{ item.name }}</span>
              <span class="theme-option__desc">{{ item.desc }}</span>
            </button>
          </div>
        </section>

        <div class="actions">
          <el-button @click="reset">重置</el-button>
          <el-button type="primary" :loading="settings.saving" @click="save">保存设置</el-button>
        </div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import PageHeader from '../../components/PageHeader.vue'
import { musicOptions, type MusicId, type SystemSettings } from '../../api/settings'
import { useSettingsStore } from '../../stores/settings'
import { useThemeStore, type ThemeName } from '../../stores/theme'
import { useBackgroundMusic } from '../../composables/useBackgroundMusic'

const settings = useSettingsStore()
const theme = useThemeStore()
const {
  blocked: musicBlocked,
  play: playMusic,
  stop: stopMusic
} = useBackgroundMusic()

const form = reactive<SystemSettings>({ ...settings.settings, subjects: [...settings.settings.subjects] })

const normalizedSubjects = computed(() => {
  const unique = new Set<string>()
  for (const raw of form.subjects) {
    const subject = raw.trim()
    if (subject) unique.add(subject)
  }
  return [...unique]
})

function syncFromStore() {
  Object.assign(form, { ...settings.settings, subjects: [...settings.settings.subjects] })
}

function addSubject() {
  form.subjects.push('')
}

function removeSubject(index: number) {
  form.subjects.splice(index, 1)
  if (!normalizedSubjects.value.includes(form.defaultSubject)) {
    form.defaultSubject = normalizedSubjects.value[0] || ''
  }
}

function chooseTheme(id: ThemeName) {
  form.theme = id
  theme.setTheme(id)
}

function reset() {
  syncFromStore()
  theme.setTheme(form.theme)
}

async function save() {
  if (normalizedSubjects.value.length === 0) {
    ElMessage.error('至少保留一个科目')
    return
  }
  if (!normalizedSubjects.value.includes(form.defaultSubject)) {
    form.defaultSubject = normalizedSubjects.value[0]
  }
  const payload: SystemSettings = {
    subjects: normalizedSubjects.value,
    defaultSubject: form.defaultSubject,
    musicId: form.musicId as MusicId,
    musicEnabled: form.musicId !== 'none' && form.musicEnabled,
    defaultPomodoroMinutes: form.defaultPomodoroMinutes,
    theme: form.theme
  }
  await settings.save(payload)
  if (payload.musicEnabled) playMusic()
  else stopMusic()
}

watch(() => settings.settings, syncFromStore, { deep: true })
watch(() => form.musicId, (id) => {
  if (id === 'none') form.musicEnabled = false
})

onMounted(async () => {
  if (!settings.loaded) await settings.load()
  syncFromStore()
})
</script>

<style scoped>
.page { max-width: 920px; }
.section { margin: 0; }
.section__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}
.section__head h2 {
  margin: 0;
  font-size: var(--fs-lg);
}
.subject-list {
  display: grid;
  gap: 10px;
}
.subject-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 10px;
}
.unit {
  margin-left: 8px;
  color: var(--ink-faint);
}
.option-desc {
  float: right;
  color: var(--ink-faint);
  font-size: var(--fs-xs);
}
.theme-list {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 10px;
}
.theme-option {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: var(--surface);
  color: var(--ink);
  cursor: pointer;
  text-align: left;
}
.theme-option--active {
  border-color: var(--cinnabar);
  box-shadow: 0 0 0 1px var(--cinnabar) inset;
}
.theme-option__name { font-weight: 600; }
.theme-option__desc {
  color: var(--ink-faint);
  font-size: var(--fs-xs);
}
.actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  margin-top: 22px;
}
@media (max-width: 720px) {
  .subject-row { grid-template-columns: 1fr; }
}
</style>
