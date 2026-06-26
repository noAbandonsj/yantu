<template>
  <div class="admin-dashboard">
    <PageHeader title="后台概览" subtitle="平台整体运行情况一览" />
    <el-row :gutter="20">
      <el-col :xs="12" :sm="6" v-for="card in cards" :key="card.label">
        <StatCard :label="card.label" :value="card.value" :unit="card.unit" :accent="card.accent" />
      </el-col>
    </el-row>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { adminDashboard, type AdminDashboard } from '../../api/admin'
import PageHeader from '../../components/PageHeader.vue'
import StatCard from '../../components/StatCard.vue'

const data = ref<AdminDashboard | null>(null)

const cards = computed(() => {
  const d = data.value
  return [
    { label: '用户总数', value: d?.userCount ?? 0, unit: '', accent: false },
    { label: '资料总数', value: d?.resourceCount ?? 0, unit: '', accent: false },
    { label: '待审核资料', value: d?.pendingResourceCount ?? 0, unit: '', accent: (d?.pendingResourceCount ?? 0) > 0 },
    { label: '累计学习时长', value: d?.totalStudyMinutes ?? 0, unit: '分钟', accent: false }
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
