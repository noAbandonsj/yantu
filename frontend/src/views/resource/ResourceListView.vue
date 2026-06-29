<template>
  <div class="page">
    <PageHeader title="资料中心" subtitle="共享与下载学习资料，互助前行">
      <template #actions>
        <el-button type="primary" @click="uploadVisible = true">
          <el-icon><Upload /></el-icon>
          <span>上传资料</span>
        </el-button>
      </template>
    </PageHeader>
    <el-card shadow="never">

    <el-form inline>
      <el-form-item label="关键词">
        <el-input v-model="query.keyword" clearable style="width: 180px" @change="load" />
      </el-form-item>
      <el-form-item label="分类">
        <el-input v-model="query.category" clearable style="width: 160px" @change="load" />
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
      <el-table-column prop="downloadCount" label="下载量" width="90" />
      <el-table-column prop="createdAt" label="上传时间" width="170" />
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <div class="action-buttons">
            <el-button size="small" type="primary" @click="download(row)">
              <el-icon><Download /></el-icon>
              <span>下载</span>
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

    <el-dialog v-model="uploadVisible" title="上传资料" width="500px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="标题" prop="title"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="分类" prop="category"><el-input v-model="form.category" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="form.description" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="文件">
          <el-upload :auto-upload="false" :on-change="onFile" :on-remove="onRemove" :limit="1" :file-list="fileList" accept=".pdf,.doc,.docx,.ppt,.pptx,.xls,.xlsx,.zip,.md,.txt">
            <el-button>
              <el-icon><Paperclip /></el-icon>
              <span>选择文件</span>
            </el-button>
          </el-upload>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="uploadVisible = false">取消</el-button>
        <el-button type="primary" :loading="uploading" @click="upload">上传</el-button>
      </template>
    </el-dialog>
  </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, type FormInstance, type FormRules, type UploadFile } from 'element-plus'
import { Search, Upload, Download, Paperclip } from '@element-plus/icons-vue'
import { listApprovedResources, uploadResource, downloadResource, type ResourceItem, type ResourceQuery } from '../../api/resources'
import PageHeader from '../../components/PageHeader.vue'

const list = ref<ResourceItem[]>([])
const loading = ref(false)
const total = ref(0)
const query = reactive<ResourceQuery>({ page: 1, size: 10 })

const uploadVisible = ref(false)
const uploading = ref(false)
const formRef = ref<FormInstance>()
const file = ref<File | null>(null)
const fileList = ref<UploadFile[]>([])
const form = reactive({ title: '', category: '', description: '' })
const rules: FormRules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  category: [{ required: true, message: '请输入分类', trigger: 'blur' }]
}

function formatSize(bytes: number) {
  if (bytes < 1024) return bytes + ' B'
  if (bytes < 1024 * 1024) return (bytes / 1024).toFixed(1) + ' KB'
  return (bytes / 1024 / 1024).toFixed(1) + ' MB'
}

async function load() {
  loading.value = true
  try {
    const page = await listApprovedResources(query)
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
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  if (!file.value) {
    ElMessage.error('请选择文件')
    return
  }
  uploading.value = true
  try {
    await uploadResource({ title: form.title, category: form.category, description: form.description || undefined }, file.value)
    ElMessage.success('上传成功，等待管理员审核')
    uploadVisible.value = false
    Object.assign(form, { title: '', category: '', description: '' })
    file.value = null
    fileList.value = []
  } catch (err: unknown) {
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || '上传失败'
    ElMessage.error(message)
  } finally {
    uploading.value = false
  }
}

async function download(row: ResourceItem) {
  try {
    await downloadResource(row.id)
  } catch (err: unknown) {
    ElMessage.error('下载失败')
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
