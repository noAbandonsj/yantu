<template>
  <div class="dashboard">
    <el-row :gutter="20">
      <el-col :span="6" v-for="card in cards" :key="card.label">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-label">{{ card.label }}</div>
          <div class="stat-value">{{ card.value }}<span class="stat-unit">{{ card.unit }}</span></div>
        </el-card>
      </el-col>
    </el-row>
    <el-card shadow="never" class="welcome-card">
      <h2>你好，{{ auth.nickname || '同学' }} 👋</h2>
      <p>欢迎回到研途助手，今天也要坚持学习哦！</p>
      <el-button type="primary" @click="$router.push('/pomodoro')">开始番茄钟</el-button>
      <el-button @click="$router.push('/checkin')">每日打卡</el-button>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getOverview, type Overview } from '../../api/statistics'
import { useAuthStore } from '../../stores/auth'

const auth = useAuthStore()
const overview = ref<Overview | null>(null)

const cards = computed(() => {
  const o = overview.value
  return [
    { label: '今日学习', value: o?.todayMinutes ?? 0, unit: '分钟' },
    { label: '本周学习', value: o?.weekMinutes ?? 0, unit: '分钟' },
    { label: '累计学习', value: o?.totalMinutes ?? 0, unit: '分钟' },
    { label: '连续打卡', value: o?.continuousDays ?? 0, unit: '天' }
  ]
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
.stat-card { text-align: center; }
.stat-label { color: #909399; font-size: 14px; }
.stat-value { font-size: 30px; font-weight: 600; color: #303133; margin-top: 8px; }
.stat-unit { font-size: 14px; color: #909399; margin-left: 4px; font-weight: normal; }
.welcome-card { margin-top: 20px; }
.welcome-card h2 { margin: 0 0 8px; color: #303133; }
.welcome-card p { color: #909399; margin: 0 0 16px; }
</style>
