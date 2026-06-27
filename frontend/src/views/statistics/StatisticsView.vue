<template>
  <div class="statistics">
    <PageHeader title="学习统计" subtitle="回顾近期学习节奏与计划进度" />

    <el-row :gutter="20">
      <el-col :xs="12" :sm="6" v-for="card in cards" :key="card.label">
        <StatCard :label="card.label" :value="card.value" :unit="card.unit" />
      </el-col>
    </el-row>

    <el-row :gutter="20" class="chart-row">
      <el-col :xs="24" :md="14">
        <el-card shadow="never">
          <template #header>
            <div class="card-head">
              <span class="card-head__title t-display">每日学习时长</span>
              <span class="card-head__sub">最近 7 天 · 分钟</span>
            </div>
          </template>
          <div ref="dailyChartEl" class="chart"></div>
        </el-card>
      </el-col>
      <el-col :xs="24" :md="10">
        <el-card shadow="never">
          <template #header>
            <div class="card-head">
              <span class="card-head__title t-display">科目分布</span>
              <span class="card-head__sub">本月 · 分钟</span>
            </div>
          </template>
          <div ref="subjectChartEl" class="chart"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="progress-card">
      <template #header>
        <div class="card-head">
          <span class="card-head__title t-display">计划进度</span>
        </div>
      </template>
      <div v-for="p in plans" :key="p.planId" class="progress-item">
        <div class="progress-label">
          {{ p.title }}<span class="progress-sub">（{{ p.subject }} · 今日 {{ p.todayCompletedMinutes }} 分钟 / 累计 {{ p.completedMinutes }} 分钟）</span>
        </div>
        <el-progress :percentage="p.progressPercent" :stroke-width="14" :status="p.progressPercent >= 100 ? 'success' : ''" />
      </div>
      <el-empty v-if="!plans.length" description="暂无计划" />
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted, nextTick } from 'vue'
import * as echarts from 'echarts'
import { ElMessage } from 'element-plus'
import {
  getOverview, getDaily, getSubjects, getPlanProgress,
  type Overview, type DailyMinutes, type SubjectMinutes, type PlanProgress
} from '../../api/statistics'
import { chartTheme, useChartTheme } from '../../composables/useChartTheme'
import PageHeader from '../../components/PageHeader.vue'
import StatCard from '../../components/StatCard.vue'

const overview = ref<Overview | null>(null)
const daily = ref<DailyMinutes[]>([])
const subjects = ref<SubjectMinutes[]>([])
const plans = ref<PlanProgress[]>([])

const dailyChartEl = ref<HTMLElement>()
const subjectChartEl = ref<HTMLElement>()
let dailyChart: echarts.ECharts | null = null
let subjectChart: echarts.ECharts | null = null

const cards = computed(() => {
  const o = overview.value
  return [
    { label: '今日学习', value: o?.todayMinutes ?? 0, unit: '分钟' },
    { label: '本周学习', value: o?.weekMinutes ?? 0, unit: '分钟' },
    { label: '本月学习', value: o?.monthMinutes ?? 0, unit: '分钟' },
    { label: '计划数量', value: plans.value.length, unit: '个' }
  ]
})

function renderDaily() {
  if (!dailyChartEl.value) return
  const t = chartTheme()
  if (!dailyChart) dailyChart = echarts.init(dailyChartEl.value)
  dailyChart.setOption({
    tooltip: { trigger: 'axis', backgroundColor: t.paper, borderColor: t.line, textStyle: { color: t.ink } },
    grid: { left: 36, right: 16, top: 16, bottom: 28 },
    xAxis: {
      type: 'category',
      data: daily.value.map((d) => d.date.slice(5)),
      axisLine: { lineStyle: { color: t.line } },
      axisLabel: { color: t.inkFaint, fontSize: 11 },
      axisTick: { show: false }
    },
    yAxis: {
      type: 'value',
      splitLine: { lineStyle: { color: t.line } },
      axisLabel: { color: t.inkFaint, fontSize: 11 }
    },
    series: [{
      type: 'line',
      smooth: true,
      symbol: 'circle',
      symbolSize: 6,
      data: daily.value.map((d) => d.minutes),
      lineStyle: { color: t.cinnabar, width: 2 },
      itemStyle: { color: t.cinnabar },
      areaStyle: {
        color: new echarts.graphic.LinearGradient(0, 0, 0, 1, [
          { offset: 0, color: 'rgba(184,58,43,0.18)' },
          { offset: 1, color: 'rgba(184,58,43,0.01)' }
        ])
      }
    }]
  })
}

function renderSubject() {
  if (!subjectChartEl.value) return
  const t = chartTheme()
  if (!subjectChart) subjectChart = echarts.init(subjectChartEl.value)
  subjectChart.setOption({
    tooltip: { trigger: 'item', backgroundColor: t.paper, borderColor: t.line, textStyle: { color: t.ink } },
    legend: { bottom: 0, textStyle: { color: t.inkFaint } },
    series: [{
      type: 'pie',
      radius: ['42%', '70%'],
      itemStyle: { borderColor: t.paper, borderWidth: 2 },
      label: { color: t.inkSoft },
      color: t.palette,
      data: subjects.value.map((s) => ({ name: s.subject, value: s.minutes }))
    }]
  })
}

function renderAll() {
  renderDaily()
  renderSubject()
}

function onResize() {
  dailyChart?.resize()
  subjectChart?.resize()
}

async function load() {
  try {
    const [o, d, s, p] = await Promise.all([
      getOverview(), getDaily(7), getSubjects('month'), getPlanProgress()
    ])
    overview.value = o
    daily.value = d
    subjects.value = s
    plans.value = p
    await nextTick()
    renderAll()
  } catch (err: unknown) {
    ElMessage.error('加载统计数据失败')
  }
}

onMounted(() => {
  load()
  window.addEventListener('resize', onResize)
})
onUnmounted(() => {
  window.removeEventListener('resize', onResize)
  dailyChart?.dispose()
  subjectChart?.dispose()
})

// Re-theme charts when the active theme changes.
useChartTheme(renderAll)
</script>

<style scoped>
.chart-row {
  margin-top: 20px;
}
.chart {
  height: 320px;
}
.progress-card {
  margin-top: 20px;
}
.card-head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
}
.card-head__title {
  font-size: var(--fs-h3);
  color: var(--ink);
}
.card-head__sub {
  font-size: var(--fs-xs);
  color: var(--ink-faint);
  letter-spacing: 0.06em;
}
.progress-item {
  margin-bottom: 18px;
}
.progress-item:last-child {
  margin-bottom: 0;
}
.progress-label {
  margin-bottom: 6px;
  color: var(--ink-soft);
  font-size: 12px;
  line-height: 1.35;
}
.progress-sub {
  color: var(--ink-faint);
  font-size: 11px;
}
</style>
