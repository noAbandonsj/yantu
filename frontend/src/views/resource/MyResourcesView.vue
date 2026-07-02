<template>
  <div class="page">
    <PageHeader title="我的资料" subtitle="个人私有资料库，可申请发布到资料中心">
      <template #actions>
        <el-button type="primary" @click="uploadVisible = true">
          <el-icon><Upload /></el-icon>
          <span>上传到我的资料</span>
        </el-button>
      </template>
    </PageHeader>

    <el-card shadow="never">
      <el-form inline>
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" clearable style="width: 180px" @change="load" />
        </el-form-item>
        <el-form-item label="发布状态">
          <el-select v-model="query.publishStatus" clearable style="width: 140px" @change="load">
            <el-option label="未发布" value="UNPUBLISHED" />
            <el-option label="待审核" value="PENDING" />
            <el-option label="已发布" value="APPROVED" />
            <el-option label="已拒绝" value="REJECTED" />
            <el-option label="已下架" value="OFFLINE" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button @click="load">
            <el-icon><Search /></el-icon>
            <span>查询</span>
          </el-button>
        </el-form-item>
      </el-form>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="title" label="标题" min-width="120" show-overflow-tooltip />
        <el-table-column prop="category" label="分类" width="90" show-overflow-tooltip />
        <el-table-column prop="fileType" label="类型" width="70" />
        <el-table-column prop="fileSize" label="大小" width="84">
          <template #default="{ row }">{{ formatSize(row.fileSize) }}</template>
        </el-table-column>
        <el-table-column prop="publishStatus" label="发布状态" width="90">
          <template #default="{ row }">
            <el-tag :type="statusType(row.publishStatus)">{{ statusText(row.publishStatus) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="rejectReason" label="拒绝原因" min-width="90" show-overflow-tooltip>
          <template #default="{ row }">{{ row.rejectReason || '-' }}</template>
        </el-table-column>
        <el-table-column prop="createdAt" label="上传时间" width="136" show-overflow-tooltip>
          <template #default="{ row }">{{ formatDateTime(row.createdAt) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="278">
          <template #default="{ row }">
            <div class="action-buttons">
              <el-button size="small" @click="download(row)">
                <el-icon><Download /></el-icon>
                <span>下载</span>
              </el-button>
              <el-button size="small" type="primary" :disabled="!canPublish(row)" @click="openPublish(row)">
                <el-icon><Promotion /></el-icon>
                <span>{{ row.publishStatus === 'UNPUBLISHED' ? '申请发布' : '重新申请' }}</span>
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

      <el-dialog v-model="uploadVisible" title="上传到我的资料" width="500px">
        <el-form ref="uploadFormRef" :model="uploadForm" :rules="rules" label-width="80px">
          <el-form-item label="标题" prop="title">
            <el-input v-model="uploadForm.title" />
          </el-form-item>
          <el-form-item label="分类" prop="category">
            <el-input v-model="uploadForm.category" />
          </el-form-item>
          <el-form-item label="描述">
            <el-input v-model="uploadForm.description" type="textarea" :rows="2" />
          </el-form-item>
          <el-form-item label="文件">
            <el-upload
              v-model:file-list="fileList"
              :auto-upload="false"
              :on-change="onFile"
              :on-remove="onRemove"
              :limit="1"
              accept=".pdf,.doc,.docx,.ppt,.pptx,.xls,.xlsx,.zip,.md,.txt"
            >
              <el-button>
                <el-icon><Paperclip /></el-icon>
                <span>选择文件</span>
              </el-button>
            </el-upload>
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="uploadVisible = false">取消</el-button>
          <el-button type="primary" :loading="uploading" @click="upload">保存</el-button>
        </template>
      </el-dialog>

      <el-dialog v-model="publishVisible" title="申请发布到资料中心" width="500px">
        <el-form ref="publishFormRef" :model="publishForm" :rules="rules" label-width="80px">
          <el-form-item label="标题" prop="title">
            <el-input v-model="publishForm.title" />
          </el-form-item>
          <el-form-item label="分类" prop="category">
            <el-input v-model="publishForm.category" />
          </el-form-item>
          <el-form-item label="描述">
            <el-input v-model="publishForm.description" type="textarea" :rows="3" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="publishVisible = false">取消</el-button>
          <el-button type="primary" :loading="publishing" @click="submitPublish">提交申请</el-button>
        </template>
      </el-dialog>
    </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules, type UploadFile, type UploadUserFile } from 'element-plus'
import { Search, Upload, Download, Delete, Paperclip, Promotion } from '@element-plus/icons-vue'
import {
  listPrivateResources,
  uploadPrivateResource,
  downloadPrivateResource,
  deletePrivateResource,
  requestPrivateResourcePublish,
  type PrivateResourceItem,
  type PrivateResourceQuery,
  type PrivatePublishStatus
} from '../../api/privateResources'
import PageHeader from '../../components/PageHeader.vue'

const list = ref<PrivateResourceItem[]>([])
const loading = ref(false)
const total = ref(0)
const query = reactive<PrivateResourceQuery>({ page: 1, size: 10 })

const uploadVisible = ref(false)
const uploading = ref(false)
const uploadFormRef = ref<FormInstance>()
const file = ref<File | null>(null)
const fileList = ref<UploadUserFile[]>([])
const uploadForm = reactive({ title: '', category: '', description: '' })

const publishVisible = ref(false)
const publishing = ref(false)
const publishingRow = ref<PrivateResourceItem | null>(null)
const publishFormRef = ref<FormInstance>()
const publishForm = reactive({ title: '', category: '', description: '' })

const rules: FormRules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  category: [{ required: true, message: '请输入分类', trigger: 'blur' }]
}

function formatSize(bytes: number) {
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / 1024 / 1024).toFixed(1) + ' MB'
}

function formatDateTime(value: string) {
  return value ? value.replace('T', ' ').slice(0, 16) : '-'
}

function statusType(s: PrivatePublishStatus) {
  return s === 'APPROVED' ? 'success' : s === 'PENDING' ? 'warning' : s === 'REJECTED' ? 'danger' : s === 'OFFLINE' ? 'info' : ''
}

function statusText(s: PrivatePublishStatus) {
  if (s === 'APPROVED') return '已发布'
  if (s === 'PENDING') return '待审核'
  if (s === 'REJECTED') return '已拒绝'
  if (s === 'OFFLINE') return '已下架'
  return '未发布'
}

function canPublish(row: PrivateResourceItem) {
  return row.publishStatus === 'UNPUBLISHED' || row.publishStatus === 'REJECTED' || row.publishStatus === 'OFFLINE'
}

async function load() {
  loading.value = true
  try {
    const page = await listPrivateResources(query)
    list.value = page.records
    total.value = page.total
  } catch (err: unknown) {
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

function onFile(f: UploadFile) {
  file.value = f.raw ?? null
}

function onRemove() {
  file.value = null
}

async function upload() {
  if (!uploadFormRef.value) return
  const valid = await uploadFormRef.value.validate().catch(() => false)
  if (!valid) return
  if (!file.value) {
    ElMessage.error('请选择文件')
    return
  }
  uploading.value = true
  try {
    await uploadPrivateResource({ title: uploadForm.title, category: uploadForm.category, description: uploadForm.description || undefined }, file.value)
    ElMessage.success('已保存到我的资料')
    uploadVisible.value = false
    Object.assign(uploadForm, { title: '', category: '', description: '' })
    file.value = null
    fileList.value = []
    await load()
  } catch (err: unknown) {
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || '上传失败'
    ElMessage.error(message)
  } finally {
    uploading.value = false
  }
}

async function download(row: PrivateResourceItem) {
  try {
    await downloadPrivateResource(row.id)
  } catch (err: unknown) {
    ElMessage.error('下载失败')
  }
}

async function remove(row: PrivateResourceItem) {
  const confirmed = await ElMessageBox.confirm(`确定删除「${row.title}」吗？已发布到资料中心的公共副本不会被删除。`, '删除资料', { type: 'warning' })
    .then(() => true)
    .catch(() => false)
  if (!confirmed) return
  try {
    await deletePrivateResource(row.id)
    ElMessage.success('删除成功')
    await load()
  } catch (err: unknown) {
    ElMessage.error('删除失败')
  }
}

function openPublish(row: PrivateResourceItem) {
  publishingRow.value = row
  Object.assign(publishForm, {
    title: row.title,
    category: row.category,
    description: row.description || ''
  })
  publishVisible.value = true
}

async function submitPublish() {
  if (!publishFormRef.value || !publishingRow.value) return
  const valid = await publishFormRef.value.validate().catch(() => false)
  if (!valid) return
  publishing.value = true
  try {
    await requestPrivateResourcePublish(publishingRow.value.id, {
      title: publishForm.title,
      category: publishForm.category,
      description: publishForm.description || undefined
    })
    ElMessage.success('已提交发布申请，等待管理员审核')
    publishVisible.value = false
    publishingRow.value = null
    await load()
  } catch (err: unknown) {
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || '申请发布失败'
    ElMessage.error(message)
  } finally {
    publishing.value = false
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
  gap: 8px;
  flex-wrap: nowrap;
  white-space: nowrap;
}
.action-buttons :deep(.el-button + .el-button) {
  margin-left: 0;
}
.action-buttons :deep(.el-button--small) {
  padding-left: 9px;
  padding-right: 9px;
}
</style>
