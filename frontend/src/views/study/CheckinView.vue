<template>
  <div class="page">
    <PageHeader title="每日打卡" subtitle="一日一签，让坚持成为习惯" />
    <el-card shadow="never">
    <el-alert :type="todayCheckinCount > 0 ? 'success' : 'info'" :closable="false" show-icon class="alert">
      <template v-if="todayCheckinCount > 0">
        今天已经打卡 {{ todayCheckinCount }} 次，继续加油！累计今日学习 {{ todayMinutes }} 分钟，可继续打卡。
      </template>
      <template v-else>
        今天还没有打卡，点击下方按钮完成今日打卡。
      </template>
    </el-alert>
    <el-form inline>
      <el-form-item label="备注">
        <el-input v-model="remark" placeholder="今日学习心得（选填）" style="width: 320px" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" @click="doCheckin">立即打卡</el-button>
      </el-form-item>
    </el-form>

    <el-divider>最近 30 天打卡记录</el-divider>
    <el-table :data="records" border stripe>
      <el-table-column prop="checkinDate" label="日期" width="140" />
      <el-table-column prop="studyMinutes" label="学习时长" width="120">
        <template #default="{ row }">{{ row.studyMinutes }} 分钟</template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" />
    </el-table>
  </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { checkin, recentCheckins, type CheckinRecord } from '../../api/study'
import PageHeader from '../../components/PageHeader.vue'

const remark = ref('')
const loading = ref(false)
const records = ref<CheckinRecord[]>([])

const today = new Date().toISOString().slice(0, 10)
const todayCheckinCount = computed(() => records.value.filter((r) => r.checkinDate === today).length)
const todayMinutes = computed(() => records.value.find((r) => r.checkinDate === today)?.studyMinutes ?? 0)

async function load() {
  try {
    records.value = await recentCheckins(30)
  } catch (err: unknown) {
    ElMessage.error('加载打卡记录失败')
  }
}

async function doCheckin() {
  loading.value = true
  try {
    await checkin({ remark: remark.value || undefined })
    ElMessage.success('打卡成功')
    remark.value = ''
    load()
  } catch (err: unknown) {
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || '打卡失败'
    ElMessage.error(message)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.page { max-width: 900px; }
.alert { margin-bottom: 16px; }
</style>
