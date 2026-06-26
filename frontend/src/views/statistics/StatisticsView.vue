<template>
  <div class="statistics">
    <el-row :gutter="20">
      <el-col :span="6" v-for="card in cards" :key="card.label">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-label">{{ card.label }}</div>
          <div class="stat-value">{{ card.value }}<span class="unit">{{ card.unit }}</span></div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="20" class="chart-row">
      <el-col :span="14">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>每日学习时长（最近 7 天）</span>
            </div>
          </template>
          <div ref="dailyChartEl" class="chart"></div>
        </el-card>
      </el-col>
      <el-col :span="10">
        <el-card shadow="never">
          <template #header>科目分布（本月）</template>
          <div ref="subjectChartEl" class="chart"></div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="progress-card">
      <template #header>计划进度</template>
      <div v-for="p in plans" :key="p.planId" class="progress-item">
        <div class="progress-label">{{ p.title }}（{{ p.subject }}）</div>
        <el-progress :percentage="p.progress" :status="p.progress >= 100 ? 'success' : ''" />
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
  if (!dailyChart) dailyChart = echarts.init(dailyChartEl.value)
  dailyChart.setOption({
    tooltip: { trigger: 'axis' },
    xAxis: { type: 'category', data: daily.value.map((d) => d.date) },
    yAxis: { type: 'value', name: '分钟' },
    series: [{ type: 'line', smooth: true, areaStyle: {}, data: daily.value.map((d) => d.minutes) }]
  })
}

function renderSubject() {
  if (!subjectChartEl.value) return
  if (!subjectChart) subjectChart = echarts.init(subjectChartEl.value)
  subjectChart.setOption({
    tooltip: { trigger: 'item' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie', radius: ['40%', '70%'],
      data: subjects.value.map((s) => ({ name: s.subject, value: s.minutes }))
    }]
  })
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
    renderDaily()
    renderSubject()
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
</script>

<style scoped>
.stat-card { text-align: center; }
.stat-label { color: #909399; font-size: 14px; }
.stat-value { font-size: 28px; font-weight: 600; color: #303133; margin-top: 8px; }
.unit { font-size: 13px; color: #909399; margin-left: 4px; font-weight: normal; }
.chart-row { margin-top: 20px; }
.chart { height: 320px; }
.progress-card { margin-top: 20px; }
.progress-item { margin-bottom: 16px; }
.progress-label { margin-bottom: 6px; color: #606266; }
</style>
