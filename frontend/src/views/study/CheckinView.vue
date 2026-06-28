<template>
  <div class="page">
    <PageHeader title="每日打卡" subtitle="一日一签，让坚持成为习惯" />
    <el-card shadow="never">
    <el-alert v-if="todayChecked" type="success" :closable="false" show-icon class="alert">
      今天已经打卡啦，继续加油！累计今日学习 {{ todayMinutes }} 分钟。
    </el-alert>
    <el-alert v-else type="info" :closable="false" show-icon class="alert">
      今天还没有打卡，点击下方按钮完成今日打卡。
    </el-alert>
    <el-form inline>
      <el-form-item label="备注">
        <el-input v-model="remark" placeholder="今日学习心得（选填）" style="width: 320px" />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="loading" :disabled="todayChecked" @click="doCheckin" class="checkin-btn">
          <svg class="checkin-btn__seal" viewBox="0 0 24 24" width="14" height="14" aria-hidden="true">
            <rect x="3" y="3" width="18" height="18" rx="2.5" fill="currentColor" />
            <text x="12" y="16.5" text-anchor="middle" fill="var(--surface)" font-size="11" font-weight="700" font-family="serif">签</text>
          </svg>
          立即打卡
        </el-button>
      </el-form-item>
    </el-form>

    <el-divider>最近 30 天打卡记录</el-divider>
    <el-table :data="records" border stripe>
      <el-table-column prop="checkinDate" label="日期" width="140" />
      <el-table-column prop="studyMinutes" label="学习时长" width="120">
        <template #default="{ row }">{{ row.studyMinutes }} 分钟</template>
      </el-table-column>
      <el-table-column prop="remark" label="备注" min-width="220">
        <template #default="{ row }">
          <div class="remark-cell">
            <span class="remark-text">{{ row.remark || '无备注' }}</span>
            <el-button size="small" text type="primary" @click="openRemarkDialog(row)">编辑</el-button>
          </div>
        </template>
      </el-table-column>
    </el-table>
  </el-card>

  <el-dialog v-model="remarkDialog.visible" title="编辑打卡备注" width="420px" @close="remarkDialog = { visible: false, recordId: null, text: '' }">
    <el-input
      v-model="remarkDialog.text"
      type="textarea"
      maxlength="200"
      show-word-limit
      :rows="4"
      placeholder="记录今天的学习心得"
    />
    <template #footer>
      <el-button @click="remarkDialog = { visible: false, recordId: null, text: '' }">取消</el-button>
      <el-button type="primary" :loading="savingRemark" @click="saveRemark">保存</el-button>
    </template>
  </el-dialog>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { ElMessage } from 'element-plus'
import { checkin, recentCheckins, updateCheckinRemark, type CheckinRecord } from '../../api/study'
import PageHeader from '../../components/PageHeader.vue'
import { formatAppDate } from '../../utils/date'

const remark = ref('')
const loading = ref(false)
const records = ref<CheckinRecord[]>([])
const savingRemark = ref(false)
const remarkDialog = ref({ visible: false, recordId: null as number | null, text: '' })
let dateRefreshTimer: ReturnType<typeof window.setInterval> | undefined

const today = ref(formatAppDate())
const todayChecked = computed(() => records.value.some((r) => r.checkinDate === today.value))
const todayMinutes = computed(() => records.value.find((r) => r.checkinDate === today.value)?.studyMinutes ?? 0)

async function load() {
  try {
    records.value = await recentCheckins(30)
  } catch (err: unknown) {
    ElMessage.error('加载打卡记录失败')
  }
}

function refreshIfDateChanged() {
  const current = formatAppDate()
  if (current === today.value) return
  today.value = current
  void load()
}

function refreshWhenVisible() {
  if (!document.hidden) refreshIfDateChanged()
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

function openRemarkDialog(row: CheckinRecord) {
  remarkDialog.value = { visible: true, recordId: row.id, text: row.remark || '' }
}

async function saveRemark() {
  const dialog = remarkDialog.value
  if (dialog.recordId == null) return
  savingRemark.value = true
  try {
    await updateCheckinRemark(dialog.recordId, { remark: dialog.text || undefined })
    const record = records.value.find((r) => r.id === dialog.recordId)
    if (record) record.remark = dialog.text || undefined
    ElMessage.success('备注已更新')
    remarkDialog.value = { visible: false, recordId: null, text: '' }
  } catch (err: unknown) {
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || '保存备注失败'
    ElMessage.error(message)
  } finally {
    savingRemark.value = false
  }
}

onMounted(() => {
  void load()
  dateRefreshTimer = window.setInterval(refreshIfDateChanged, 60_000)
  window.addEventListener('focus', refreshIfDateChanged)
  document.addEventListener('visibilitychange', refreshWhenVisible)
})

onUnmounted(() => {
  if (dateRefreshTimer) {
    window.clearInterval(dateRefreshTimer)
  }
  window.removeEventListener('focus', refreshIfDateChanged)
  document.removeEventListener('visibilitychange', refreshWhenVisible)
})
</script>

<style scoped>
.page { max-width: 900px; }
.alert { margin-bottom: 16px; }
.remark-cell {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}
.remark-text {
  min-width: 0;
  color: var(--ink-soft);
  overflow-wrap: anywhere;
}
.checkin-btn {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}
.checkin-btn__seal {
  flex: 0 0 auto;
  display: block;
}
</style>
