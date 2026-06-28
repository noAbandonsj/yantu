<template>
  <div class="page">
    <PageHeader title="系统设置" subtitle="管理科目、音乐、学习偏好和界面外观" />

    <div class="paper" v-loading="settings.loading">
      <div class="paper__col paper__col--left">
        <section class="section">
          <h2 class="section__title">学习科目</h2>
          <p class="section__lead">这些是你正在学或在管的所有科目，会出现在打卡、计划和错题里。</p>
          <div class="subject-list">
            <div v-for="(_subject, index) in form.subjects" :key="index" class="subject-row">
              <el-input v-model="form.subjects[index]" maxlength="30" show-word-limit />
              <el-button :disabled="form.subjects.length <= 1" @click="removeSubject(index)">
                <el-icon><Delete /></el-icon>
                <span>删除</span>
              </el-button>
            </div>
          </div>
          <el-button class="subject-add" size="small" plain @click="addSubject">
            <el-icon><Plus /></el-icon>
            <span>新增科目</span>
          </el-button>
        </section>

        <section class="section">
          <h2 class="section__title">默认偏好</h2>
          <p class="section__lead">打开新打卡、新计划时使用的默认项，避免每次重新挑选。</p>
          <el-form label-position="top">
            <el-form-item label="默认科目">
              <el-select v-model="form.defaultSubject" filterable>
                <el-option v-for="subject in normalizedSubjects" :key="subject" :label="subject" :value="subject" />
              </el-select>
            </el-form-item>
            <el-form-item label="番茄钟时长">
              <div class="pomodoro">
                <el-input-number v-model="form.defaultPomodoroMinutes" :min="1" :max="180" />
                <div class="pomodoro__meta">
                  <span class="unit">分钟</span>
                  <span class="pomodoro__hint">经典 25 分钟，1–180 可调</span>
                </div>
              </div>
            </el-form-item>
          </el-form>
        </section>

        <section class="section">
          <h2 class="section__title">AI 错题</h2>
          <p class="section__lead">控制 AI 识别图片或题目后，错题进入错题本前是否需要确认。</p>
          <el-radio-group v-model="form.aiWrongQuestionSaveMode" class="ai-mode">
            <el-radio-button label="DRAFT_CONFIRM">草稿确认</el-radio-button>
            <el-radio-button label="AUTO_SAVE">自动保存</el-radio-button>
          </el-radio-group>
        </section>
      </div>

      <div class="paper__fold" aria-hidden="true">
        <span class="paper__fold-line" />
      </div>

      <div class="paper__col paper__col--right">
        <section class="section">
          <h2 class="section__title">背景音乐</h2>
          <p class="section__lead">选一首在长时段专注时循环播放的背景音。</p>
          <el-form label-position="top">
            <el-form-item label="曲目">
              <el-select v-model="form.musicId" class="music-select">
                <el-option v-for="item in musicOptions" :key="item.id" :label="item.name" :value="item.id">
                  <div class="music-option">
                    <span class="music-option__name">{{ item.name }}</span>
                    <span class="music-option__desc">{{ item.desc }}</span>
                  </div>
                </el-option>
              </el-select>
            </el-form-item>
            <el-form-item label="进入系统自动播放">
              <div class="music-toggle">
                <el-switch v-model="form.musicEnabled" :disabled="form.musicId === 'none'" />
                <span class="music-toggle__hint">{{ form.musicId === 'none' ? '需先选择曲目' : '登录后即开始播放' }}</span>
              </div>
            </el-form-item>
            <el-alert
              v-if="musicBlocked"
              type="warning"
              show-icon
              :closable="false"
              title="浏览器阻止了自动播放，请点击右上角耳机按钮播放背景音乐。"
            />
          </el-form>
        </section>

        <section class="section">
          <h2 class="section__title">外观主题</h2>
          <p class="section__lead">选择界面主题，会在所有页面立即生效。也支持从右上角刷子图标里快速切换。</p>
          <div class="theme-list">
            <button
              v-for="item in theme.themes"
              :key="item.id"
              type="button"
              class="theme-option"
              :class="{ 'theme-option--active': form.theme === item.id }"
              @click="chooseTheme(item.id)"
            >
              <span class="theme-swatch" :class="`theme-swatch--${item.id}`">
                <span class="theme-swatch__bar" />
                <span class="theme-swatch__dot" />
              </span>
              <span class="theme-option__text">
                <span class="theme-option__name">{{ item.name }}</span>
                <span class="theme-option__desc">{{ item.desc }}</span>
              </span>
              <SealMark
                v-if="form.theme === item.id"
                :size="20"
                text="选"
                tone="cinnabar"
                stamped
                class="theme-option__seal"
              />
            </button>
          </div>
        </section>
      </div>

      <div class="paper__footer">
        <el-button @click="reset">
          <el-icon><RefreshLeft /></el-icon>
          <span>放弃修改</span>
        </el-button>
        <el-button type="primary" :loading="settings.saving" @click="save">
          <el-icon><DocumentChecked /></el-icon>
          <span>保存设置</span>
        </el-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Delete, DocumentChecked, RefreshLeft } from '@element-plus/icons-vue'
import PageHeader from '../../components/PageHeader.vue'
import SealMark from '../../components/SealMark.vue'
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
    theme: form.theme,
    aiWrongQuestionSaveMode: form.aiWrongQuestionSaveMode || 'DRAFT_CONFIRM'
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
.page { max-width: 960px; }

/* ---- 「一张纸」: left col | fold | right col, with footer band ---- */
.paper {
  position: relative;
  display: grid;
  grid-template-columns: 1fr 1px 1fr;
  gap: 32px;
  padding: 28px 32px 84px;
  background: var(--paper-2);
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-sm);
}

.paper__col {
  display: flex;
  flex-direction: column;
  gap: 28px;
  min-width: 0;
}

.paper__col--right { padding-left: 0; }

/* The fold — a single hairline + a hint of paper thickness via a one-sided
 * shadow that lands on the right column, as if the page were creased inward. */
.paper__fold {
  position: relative;
  background: var(--line);
  align-self: stretch;
}
.paper__fold::after {
  content: '';
  position: absolute;
  top: 0;
  bottom: 0;
  left: 2px;
  width: 6px;
  background: linear-gradient(to right, rgba(0, 0, 0, 0.05), transparent);
  pointer-events: none;
}

.paper__footer {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
  padding: 14px 32px;
  background: var(--surface);
  border-top: 1px solid var(--line);
  border-radius: 0 0 var(--radius-lg) var(--radius-lg);
}

/* ---- Section frame: serif title + lead line (no eyebrow, no border) ---- */
.section { margin: 0; }

.section__title {
  margin: 0 0 6px;
  font-family: var(--font-display);
  font-size: 19px;
  font-weight: 600;
  color: var(--ink);
  letter-spacing: 0.005em;
  line-height: 1.3;
}

.section__lead {
  margin: 0 0 18px;
  color: var(--ink-faint);
  font-size: 13px;
  line-height: 1.65;
  max-width: 38ch;
}

/* ---- Subject list ---- */
.subject-list {
  display: grid;
  gap: 10px;
  margin-bottom: 10px;
}

.subject-row {
  display: grid;
  grid-template-columns: minmax(0, 1fr) auto;
  gap: 10px;
}

.subject-add { margin-top: 4px; }

/* ---- Pomodoro row ---- */
.pomodoro {
  display: flex;
  align-items: center;
  gap: 14px;
}
.pomodoro__meta {
  display: flex;
  align-items: baseline;
  gap: 8px;
  color: var(--ink-faint);
  font-size: var(--fs-sm);
}
.pomodoro__hint { font-size: var(--fs-xs); }

.unit { color: var(--ink-faint); }

.ai-mode {
  max-width: 100%;
}

/* ---- Music ---- */
.music-toggle {
  display: flex;
  align-items: center;
  gap: 12px;
}
.music-toggle__hint {
  color: var(--ink-faint);
  font-size: var(--fs-sm);
}

.music-option {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 2px 0;
}
.music-option__name { color: var(--ink); }
.music-option__desc {
  color: var(--ink-faint);
  font-size: var(--fs-xs);
}

/* ---- Theme options (mirror ThemeDrawer's swatch language) ---- */
.theme-list {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 10px;
}

.theme-option {
  position: relative;
  display: flex;
  align-items: center;
  gap: 12px;
  width: 100%;
  padding: 10px 12px;
  border: 1px solid var(--line);
  border-radius: var(--radius);
  background: var(--surface);
  cursor: pointer;
  text-align: left;
  transition: border-color 0.15s ease, box-shadow 0.15s ease, transform 0.15s ease;
}
.theme-option:hover {
  border-color: var(--ink-ghost);
  transform: translateY(-1px);
}
.theme-option--active {
  border-color: var(--cinnabar);
  box-shadow: 0 0 0 1px var(--cinnabar) inset;
}

.theme-swatch {
  width: 36px;
  height: 36px;
  border-radius: 3px;
  border: 1px solid var(--line);
  position: relative;
  flex: none;
  overflow: hidden;
}
.theme-swatch--ink { background: #f1efe9; }
.theme-swatch--night { background: #16140f; }
.theme-swatch--grid {
  background: #e6f0fa;
  background-image:
    linear-gradient(to right, rgba(80, 110, 140, 0.18) 1px, transparent 1px),
    linear-gradient(to bottom, rgba(80, 110, 140, 0.18) 1px, transparent 1px);
  background-size: 9px 9px;
}
.theme-swatch--sakura { background: #faeef1; }

.theme-swatch__bar {
  position: absolute;
  left: 0;
  bottom: 0;
  width: 100%;
  height: 10px;
  background: var(--cinnabar);
}
.theme-swatch--night .theme-swatch__bar { background: var(--cinnabar); }
.theme-swatch--grid .theme-swatch__bar { background: #0a3d6b; }
.theme-swatch--sakura .theme-swatch__bar { background: #7a1a3c; }

.theme-swatch__dot {
  position: absolute;
  top: 6px;
  right: 6px;
  width: 8px;
  height: 8px;
  border-radius: 2px;
  background: var(--lamp);
}
.theme-swatch--night .theme-swatch__dot { background: var(--lamp); }
.theme-swatch--grid .theme-swatch__dot { background: #2f7d62; }
.theme-swatch--sakura .theme-swatch__dot { background: #6f8f6a; }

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
  font-size: var(--fs-sm);
}
.theme-option__desc {
  color: var(--ink-faint);
  font-size: var(--fs-xs);
  line-height: 1.4;
}
.theme-option__seal {
  position: absolute;
  top: -6px;
  right: -6px;
}

/* ---- Responsive: fold goes horizontal, becomes a top divider ---- */
@media (max-width: 720px) {
  .paper {
    grid-template-columns: 1fr;
    gap: 24px;
    padding: 22px 18px 76px;
  }
  .paper__col--right { padding-left: 0; }
  .paper__fold {
    height: 1px;
    width: 100%;
  }
  .paper__fold::after {
    top: 2px;
    left: 0;
    right: 0;
    bottom: auto;
    width: auto;
    height: 6px;
    background: linear-gradient(to bottom, rgba(0, 0, 0, 0.05), transparent);
  }
  .subject-row { grid-template-columns: 1fr; }
}
</style>
