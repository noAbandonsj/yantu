<template>
  <div class="admin-dashboard">
    <el-row :gutter="20">
      <el-col :span="6" v-for="card in cards" :key="card.label">
        <el-card shadow="hover" class="stat-card">
          <div class="stat-label">{{ card.label }}</div>
          <div class="stat-value">{{ card.value }}</div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { adminDashboard, type AdminDashboard } from '../../api/admin'

const data = ref<AdminDashboard | null>(null)

const cards = computed(() => {
  const d = data.value
  return [
    { label: '用户总数', value: d?.userCount ?? 0 },
    { label: '资料总数', value: d?.resourceCount ?? 0 },
    { label: '待审核资料', value: d?.pendingResourceCount ?? 0 },
    { label: '累计学习时长', value: (d?.totalStudyMinutes ?? 0) + ' 分钟' }
  ]
})

async function load() {
  try {
    data.value = await adminDashboard()
  } catch (err: unknown) {
    ElMessage.error('加载后台数据失败')
  }
}

onMounted(load)
</script>

<style scoped>
.stat-card { text-align: center; }
.stat-label { color: #909399; font-size: 14px; }
.stat-value { font-size: 30px; font-weight: 600; color: #303133; margin-top: 8px; }
</style>
