<template>
  <div class="page">
    <PageHeader title="资料审核" subtitle="审核用户上传的资料，维护资料质量" />
    <el-card shadow="never">

    <el-form inline>
      <el-form-item label="状态">
        <el-select v-model="query.status" clearable style="width: 140px" @change="load">
          <el-option label="待审核" value="PENDING" />
          <el-option label="已通过" value="APPROVED" />
          <el-option label="已拒绝" value="REJECTED" />
          <el-option label="已下架" value="OFFLINE" />
        </el-select>
      </el-form-item>
      <el-form-item><el-button @click="load">
        <el-icon><Search /></el-icon>
        <span>查询</span>
      </el-button></el-form-item>
    </el-form>

    <el-table :data="list" v-loading="loading" border stripe>
      <el-table-column prop="title" label="标题" min-width="160" />
      <el-table-column prop="category" label="分类" width="120" />
      <el-table-column prop="fileType" label="类型" width="90" />
      <el-table-column prop="fileSize" label="大小" width="100">
        <template #default="{ row }">{{ formatSize(row.fileSize) }}</template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="downloadCount" label="下载量" width="90" />
      <el-table-column prop="createdAt" label="上传时间" width="170" />
      <el-table-column label="操作" width="280" fixed="right">
        <template #default="{ row }">
          <el-button size="small" type="success" :disabled="row.status !== 'PENDING'" @click="approve(row)">
            <el-icon><Check /></el-icon>
            <span>通过</span>
          </el-button>
          <el-button size="small" type="danger" :disabled="row.status !== 'PENDING'" @click="openReject(row)">
            <el-icon><Close /></el-icon>
            <span>拒绝</span>
          </el-button>
          <el-button size="small" :disabled="row.status !== 'APPROVED'" @click="offline(row)">
            <el-icon><RemoveFilled /></el-icon>
            <span>下架</span>
          </el-button>
        </template>
      </el-table-column>
    </el-table>

    <el-pagination
      class="pager"
      v-model:current-page="query.page"
      v-model:page-size="query.size"
      :total="total"
      :page-sizes="[10, 20, 50]"
      layout="total, sizes, prev, pager, next"
      @current-change="load"
      @size-change="load"
    />

    <el-dialog v-model="rejectVisible" title="拒绝原因" width="440px">
      <el-input v-model="rejectReason" type="textarea" :rows="3" placeholder="请输入拒绝原因" />
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="primary" :loading="reviewing" @click="confirmReject">确定拒绝</el-button>
      </template>
    </el-dialog>
  </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Check, Close, RemoveFilled } from '@element-plus/icons-vue'
import { adminResources, reviewResource } from '../../api/admin'
import type { ResourceItem } from '../../api/resources'
import PageHeader from '../../components/PageHeader.vue'

const list = ref<ResourceItem[]>([])
const loading = ref(false)
const total = ref(0)
const query = reactive<Record<string, unknown>>({ page: 1, size: 10, status: undefined })

const rejectVisible = ref(false)
const rejectReason = ref('')
const reviewing = ref(false)
const rejectingId = ref<number | null>(null)

function statusType(s: string) {
  return s === 'APPROVED' ? 'success' : s === 'PENDING' ? 'warning' : s === 'REJECTED' ? 'danger' : 'info'
}
function statusText(s: string) {
  return s === 'APPROVED' ? '已通过' : s === 'PENDING' ? '待审核' : s === 'REJECTED' ? '已拒绝' : '已下架'
}
function formatSize(bytes: number) {
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / 1024 / 1024).toFixed(1) + ' MB'
}

async function load() {
  loading.value = true
  try {
    const page = await adminResources(query)
    list.value = page.records
    total.value = page.total
  } catch (err: unknown) {
    ElMessage.error('加载资料失败')
  } finally {
    loading.value = false
  }
}

async function approve(row: ResourceItem) {
  try {
    await reviewResource(row.id, 'APPROVED')
    ElMessage.success('已通过')
    load()
  } catch (err: unknown) {
    ElMessage.error('操作失败')
  }
}

function openReject(row: ResourceItem) {
  rejectingId.value = row.id
  rejectReason.value = ''
  rejectVisible.value = true
}

async function confirmReject() {
  if (!rejectReason.value) {
    ElMessage.error('拒绝原因不能为空')
    return
  }
  if (!rejectingId.value) return
  reviewing.value = true
  try {
    await reviewResource(rejectingId.value, 'REJECTED', rejectReason.value)
    ElMessage.success('已拒绝')
    rejectVisible.value = false
    load()
  } catch (err: unknown) {
    ElMessage.error('操作失败')
  } finally {
    reviewing.value = false
  }
}

async function offline(row: ResourceItem) {
  await ElMessageBox.confirm(`确定下架「${row.title}」吗？`, '提示', { type: 'warning' })
  try {
    await reviewResource(row.id, 'OFFLINE')
    ElMessage.success('已下架')
    load()
  } catch (err: unknown) {
    ElMessage.error('操作失败')
  }
}

onMounted(load)
</script>

<style scoped>
.page { max-width: 1080px; }
.pager { margin-top: 16px; justify-content: flex-end; }
</style>
