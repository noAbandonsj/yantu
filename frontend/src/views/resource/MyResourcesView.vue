<template>
  <div class="page">
    <PageHeader title="我的资料" subtitle="管理你上传的资料与审核状态">
      <template #actions>
        <el-button type="primary" @click="$router.push('/resources')">
          <el-icon><Upload /></el-icon>
          <span>去上传</span>
        </el-button>
      </template>
    </PageHeader>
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
      <el-table-column prop="status" label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="rejectReason" label="拒绝原因" min-width="140">
        <template #default="{ row }">{{ row.rejectReason || '-' }}</template>
      </el-table-column>
      <el-table-column prop="downloadCount" label="下载量" width="90" />
      <el-table-column prop="createdAt" label="上传时间" width="170" />
      <el-table-column label="操作" width="180" fixed="right">
        <template #default="{ row }">
          <div class="action-buttons">
            <el-button size="small" @click="download(row)" :disabled="row.status !== 'APPROVED'">
              <el-icon><Download /></el-icon>
              <span>下载</span>
            </el-button>
            <el-button size="small" type="danger" @click="remove(row)">
              <el-icon><Delete /></el-icon>
              <span>删除</span>
            </el-button>
          </div>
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
  </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Upload, Download, Delete } from '@element-plus/icons-vue'
import { myResources, downloadResource, deleteResource, type ResourceItem, type ResourceQuery } from '../../api/resources'
import PageHeader from '../../components/PageHeader.vue'

const list = ref<ResourceItem[]>([])
const loading = ref(false)
const total = ref(0)
const query = reactive<ResourceQuery>({ page: 1, size: 10 })

function statusType(s: string) {
  return s === 'APPROVED' ? 'success' : s === 'PENDING' ? 'warning' : s === 'REJECTED' ? 'danger' : 'info'
}
function statusText(s: string) {
  return s === 'APPROVED' ? '已通过' : s === 'PENDING' ? '待审核' : s === 'REJECTED' ? '已拒绝' : '已下架'
}

async function load() {
  loading.value = true
  try {
    const page = await myResources(query)
    list.value = page.records
    total.value = page.total
  } catch (err: unknown) {
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

async function download(row: ResourceItem) {
  try {
    await downloadResource(row.id)
  } catch (err: unknown) {
    ElMessage.error('下载失败')
  }
}

async function remove(row: ResourceItem) {
  await ElMessageBox.confirm(`确定删除「${row.title}」吗？`, '提示', { type: 'warning' })
  try {
    await deleteResource(row.id)
    ElMessage.success('删除成功')
    load()
  } catch (err: unknown) {
    ElMessage.error('删除失败')
  }
}

onMounted(load)
</script>

<style scoped>
.page { max-width: 1080px; }
.pager { margin-top: 16px; justify-content: flex-end; }
.action-buttons {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 10px;
  white-space: nowrap;
}
.action-buttons :deep(.el-button + .el-button) {
  margin-left: 0;
}
</style>
