<template>
  <div class="dashboard">
    <PageHeader title="首页" :subtitle="greeting">
      <template #actions>
        <el-button @click="$router.push('/checkin')">
          <el-icon><Calendar /></el-icon>
          <span>每日打卡</span>
        </el-button>
        <el-button type="primary" @click="$router.push('/pomodoro')">
          <el-icon><Timer /></el-icon>
          <span>开始番茄钟</span>
        </el-button>
      </template>
    </PageHeader>

    <el-row :gutter="20" class="hero-row">
      <el-col :xs="24" :md="16">
        <div class="hero-card">
          <div class="hero-card__head">
            <span class="t-eyebrow">今日 · {{ lunarLabel }}</span>
            <span class="hero-card__tag">{{ todayChecked ? '已打卡' : '尚未打卡' }}</span>
          </div>
          <div class="hero-card__main">
            <div class="hero-card__value">
              <span class="t-mono">{{ overview?.todayMinutes ?? 0 }}</span>
              <span class="hero-card__unit">分钟</span>
            </div>
            <div class="hero-card__caption">今日专注时长</div>
          </div>
          <div class="hero-card__stats">
            <div class="mini-stat">
              <span class="mini-stat__num t-mono">{{ overview?.weekMinutes ?? 0 }}</span>
              <span class="mini-stat__label">本周 · 分钟</span>
            </div>
            <span class="mini-stat__sep" />
            <div class="mini-stat">
              <span class="mini-stat__num t-mono">{{ overview?.monthMinutes ?? 0 }}</span>
              <span class="mini-stat__label">本月 · 分钟</span>
            </div>
            <span class="mini-stat__sep" />
            <div class="mini-stat">
              <span class="mini-stat__num t-mono">{{ examDaysLeft }}</span>
              <span class="mini-stat__label">距考研 · 天</span>
            </div>
          </div>
        </div>
      </el-col>

      <el-col :xs="24" :md="8">
        <div class="streak-card">
          <SealMark :size="56" :text="todayChecked ? '已' : '签'" tone="cinnabar" stamped />
          <div class="streak-card__body">
            <span class="t-eyebrow">连续打卡</span>
            <div class="streak-card__value">
              <span class="t-mono">{{ overview?.checkinStreak ?? 0 }}</span>
              <span class="streak-card__unit">天</span>
            </div>
            <span class="streak-card__hint">{{ streakHint }}</span>
          </div>
        </div>
      </el-col>
    </el-row>

    <div class="path-card">
      <div class="path-card__head">
        <div>
          <span class="t-eyebrow">研途 · 一年之计</span>
          <p class="path-card__title t-display">{{ examYear }} 研途进度</p>
        </div>
        <div class="path-card__pct t-mono">{{ Math.round(yearProgress * 100) }}%</div>
      </div>
      <div class="path">
        <span class="path__fill" :style="{ width: yearProgress * 100 + '%' }" />
        <span class="path__today" :style="{ left: yearProgress * 100 + '%' }">
          <span class="path__today-dot" />
          <span class="path__today-label">今日</span>
        </span>
        <span class="path__end">
          <SealMark :size="22" text="考" tone="cinnabar" />
        </span>
      </div>
      <div class="path__labels">
        <span>起步 · {{ examYear }}.01</span>
        <span>考研 · {{ examLabel }}</span>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Calendar, Timer } from '@element-plus/icons-vue'
import { getOverview, type Overview } from '../../api/statistics'
import { useAuthStore } from '../../stores/auth'
import PageHeader from '../../components/PageHeader.vue'
import SealMark from '../../components/SealMark.vue'

const auth = useAuthStore()
const overview = ref<Overview | null>(null)

const greeting = computed(() => {
  const name = auth.nickname || '同学'
  const h = new Date().getHours()
  const slot = h < 6 ? '夜深了' : h < 12 ? '早安' : h < 18 ? '午安' : '晚安'
  return `${slot}，${name}。今天也要坚持学习哦。`
})

// Server-side authoritative flag: a checkin row for today exists in the
// checkin table. Sourced from GET /api/statistics/overview.todayChecked, so
// the dashboard and the checkin page stay in lockstep regardless of timezone.
const todayChecked = computed(() => overview.value?.todayChecked ?? false)

const streakHint = computed(() =>
  todayChecked.value ? '今日已打卡，保持节奏' : '今日还未打卡，去记录一下吧'
)

/* --- 途 path: journey from Jan 1 to the next 考研初试 (Dec 21) --- */
const now = new Date()
const examDate = computed(() => {
  const d = new Date(now.getFullYear(), 11, 21)
  return d.getTime() < now.getTime() ? new Date(now.getFullYear() + 1, 11, 21) : d
})
const examYear = computed(() => examDate.value.getFullYear())
const examLabel = computed(() => {
  const d = examDate.value
  return `${d.getFullYear()}.${String(d.getMonth() + 1).padStart(2, '0')}.${String(d.getDate()).padStart(2, '0')}`
})
const examDaysLeft = computed(() => Math.ceil((examDate.value.getTime() - now.getTime()) / 86400000))
const yearProgress = computed(() => {
  const start = new Date(examYear.value, 0, 1).getTime()
  const span = examDate.value.getTime() - start
  return Math.min(1, Math.max(0, (now.getTime() - start) / span))
})

const lunarLabel = computed(() => {
  const m = now.getMonth() + 1
  const d = now.getDate()
  const months = ['一', '二', '三', '四', '五', '六', '七', '八', '九', '十', '十一', '十二']
  const cn = ['〇', '一', '二', '三', '四', '五', '六', '七', '八', '九', '十']
  let day: string
  if (d <= 10) day = '初' + cn[d]
  else if (d === 20) day = '二十'
  else if (d === 30) day = '三十'
  else if (d > 20) day = '二十' + cn[d - 20]
  else day = '十' + cn[d - 10]
  return `${months[m - 1]}月${day}`
})


async function load() {
  try {
    overview.value = await getOverview()
  } catch (err: unknown) {
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || '加载概览失败'
    ElMessage.warning(message)
  }
}
onMounted(load)
</script>

<style scoped>
.dashboard {
  max-width: 1080px;
}
.hero-row {
  margin-bottom: 20px;
}
.hero-card {
  background: var(--surface);
  border: 1px solid var(--line);
  border-left: 3px solid var(--cinnabar);
  border-radius: var(--radius-lg);
  padding: 24px 26px;
  box-shadow: var(--shadow-sm);
  height: 100%;
}
.hero-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.hero-card__tag {
  font-size: var(--fs-xs);
  color: var(--ink-faint);
  border: 1px solid var(--line);
  padding: 2px 10px;
  border-radius: var(--radius-pill);
}
.hero-card__main {
  margin: 18px 0 22px;
}
.hero-card__value {
  display: flex;
  align-items: baseline;
  gap: 8px;
}
.hero-card__value .t-mono {
  font-size: 56px;
  font-weight: 700;
  color: var(--ink);
  line-height: 1;
}
.hero-card__unit {
  font-size: var(--fs-sm);
  color: var(--ink-faint);
}
.hero-card__caption {
  margin-top: 6px;
  color: var(--ink-soft);
  font-size: var(--fs-sm);
}
.hero-card__stats {
  display: flex;
  align-items: center;
  gap: 22px;
  border-top: 1px solid var(--line-soft);
  padding-top: 16px;
}
.mini-stat {
  display: flex;
  flex-direction: column;
  gap: 2px;
}
.mini-stat__num {
  font-size: var(--fs-h2);
  font-weight: 600;
  color: var(--ink);
}
.mini-stat__label {
  font-size: var(--fs-xs);
  color: var(--ink-faint);
  letter-spacing: 0.06em;
}
.mini-stat__sep {
  width: 1px;
  height: 28px;
  background: var(--line);
}

.streak-card {
  background: var(--cinnabar-soft);
  border: 1px solid var(--cinnabar-soft);
  border-radius: var(--radius-lg);
  padding: 24px;
  height: 100%;
  display: flex;
  align-items: center;
  gap: 18px;
}
.streak-card__body {
  display: flex;
  flex-direction: column;
  gap: 4px;
}
.streak-card__value {
  display: flex;
  align-items: baseline;
  gap: 4px;
}
.streak-card__value .t-mono {
  font-size: 40px;
  font-weight: 700;
  color: var(--cinnabar-ink);
  line-height: 1;
}
.streak-card__unit {
  font-size: var(--fs-sm);
  color: var(--cinnabar-ink);
}
.streak-card__hint {
  font-size: var(--fs-xs);
  color: var(--cinnabar-ink);
  opacity: 0.8;
  margin-top: 2px;
}

.path-card {
  background: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  padding: 22px 26px;
  box-shadow: var(--shadow-sm);
}
.path-card__head {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-bottom: 22px;
}
.path-card__title {
  margin: 4px 0 0;
  font-size: var(--fs-h2);
  color: var(--ink);
}
.path-card__pct {
  font-size: var(--fs-h2);
  font-weight: 700;
  color: var(--cinnabar);
}
.path {
  position: relative;
  height: 8px;
  background: var(--surface-3);
  border-radius: var(--radius-pill);
  margin: 0 12px;
}
.path__fill {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  background: linear-gradient(90deg, var(--cinnabar-deep), var(--cinnabar));
  border-radius: var(--radius-pill);
  transition: width 0.4s ease;
}
.path__today {
  position: absolute;
  top: 50%;
  transform: translate(-50%, -50%);
  display: flex;
  flex-direction: column;
  align-items: center;
}
.path__today-dot {
  width: 14px;
  height: 14px;
  border-radius: 50%;
  background: var(--surface);
  border: 3px solid var(--cinnabar);
  box-shadow: 0 0 0 4px var(--cinnabar-soft);
}
.path__today-label {
  position: absolute;
  top: -22px;
  font-size: var(--fs-xs);
  color: var(--cinnabar);
  font-weight: 600;
  white-space: nowrap;
}
.path__end {
  position: absolute;
  right: -12px;
  top: 50%;
  transform: translate(50%, -50%);
  display: flex;
  align-items: center;
  justify-content: center;
}
.path__labels {
  display: flex;
  justify-content: space-between;
  margin-top: 14px;
  padding: 0 12px;
  font-size: var(--fs-xs);
  color: var(--ink-faint);
  letter-spacing: 0.04em;
}
</style>
