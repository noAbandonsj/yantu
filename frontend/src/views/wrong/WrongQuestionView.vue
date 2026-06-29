<template>
  <div class="page">
    <PageHeader title="错题本" subtitle="记录与回顾，把错过的题变成拿分的题">
      <template #actions>
        <el-button @click="exportWrong">
          <el-icon><Download /></el-icon>
          <span>导出错题本</span>
        </el-button>
        <el-button type="primary" @click="openCreate">
          <el-icon><Plus /></el-icon>
          <span>添加错题</span>
        </el-button>
      </template>
    </PageHeader>
    <el-card shadow="never">

    <el-form inline>
      <el-form-item label="科目">
        <el-select
          v-model="query.subject"
          clearable
          filterable
          allow-create
          style="width: 140px"
          @change="load"
        >
          <el-option v-for="subject in settings.subjects" :key="subject" :label="subject" :value="subject" />
        </el-select>
      </el-form-item>
      <el-form-item label="掌握度">
        <el-select v-model="query.masteryStatus" clearable style="width: 140px" @change="load">
          <el-option label="未复习" value="UNREVIEWED" />
          <el-option label="复习中" value="REVIEWING" />
          <el-option label="已掌握" value="MASTERED" />
        </el-select>
      </el-form-item>
      <el-form-item label="关键词">
        <el-input v-model="query.keyword" clearable style="width: 160px" @change="load" />
      </el-form-item>
      <el-form-item><el-button @click="load">
        <el-icon><Search /></el-icon>
        <span>查询</span>
      </el-button></el-form-item>
    </el-form>

    <el-table :data="list" v-loading="loading" border stripe>
      <el-table-column prop="title" label="标题" min-width="220" show-overflow-tooltip />
      <el-table-column prop="subject" label="科目" width="120" />
      <el-table-column prop="difficulty" label="难度" width="90">
        <template #default="{ row }">{{ difficultyText(row.difficulty) }}</template>
      </el-table-column>
      <el-table-column prop="masteryStatus" label="掌握度" width="120">
        <template #default="{ row }">
          <el-select
            :model-value="row.masteryStatus"
            size="small"
            class="mastery-select"
            :class="masterySelectClass(row.masteryStatus)"
            @change="(v: string) => changeMastery(row, v)"
          >
            <el-option label="未复习" value="UNREVIEWED" />
            <el-option label="复习中" value="REVIEWING" />
            <el-option label="已掌握" value="MASTERED" />
          </el-select>
        </template>
      </el-table-column>
      <el-table-column prop="createdAt" label="创建时间" width="170" />
      <el-table-column label="操作" width="230" fixed="right">
        <template #default="{ row }">
          <div class="action-buttons">
              <el-button v-if="row.imageUrl" size="small" @click="viewImage(row)">
                <el-icon><Picture /></el-icon>
                <span>查看图片</span>
              </el-button>
              <el-button size="small" @click="openEdit(row)">
                <el-icon><Edit /></el-icon>
                <span>编辑</span>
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

    <el-dialog v-model="dialogVisible" :title="editing ? '编辑错题' : '添加错题'" width="600px" @close="onEditClose">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="80px">
        <el-form-item label="标题" prop="title"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="科目" prop="subject">
          <el-select v-model="form.subject" filterable allow-create>
            <el-option v-for="subject in settings.subjects" :key="subject" :label="subject" :value="subject" />
          </el-select>
        </el-form-item>
        <el-form-item label="难度" prop="difficulty">
          <el-select v-model="form.difficulty">
            <el-option label="简单" value="EASY" />
            <el-option label="中等" value="MEDIUM" />
            <el-option label="困难" value="HARD" />
          </el-select>
        </el-form-item>
        <el-form-item label="内容"><el-input v-model="form.content" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="答案"><el-input v-model="form.answer" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="解析"><el-input v-model="form.analysis" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="图片">
          <el-upload :auto-upload="false" :on-change="onFile" :on-remove="onRemove" accept=".jpg,.jpeg,.png,.webp" :file-list="fileList">
            <el-button>
              <el-icon><PictureFilled /></el-icon>
              <span>选择图片</span>
            </el-button>
          </el-upload>
          <div v-if="editImageUrl" class="current-image">
            <span class="current-image__label">当前图片（选择新图片将替换）：</span>
            <el-image :src="editImageUrl" :preview-src-list="[editImageUrl]" preview-teleported fit="contain" class="current-image__img" />
          </div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="previewVisible" title="错题图片" width="640px" @close="onPreviewClose">
      <div class="preview-wrap">
        <el-image :src="previewUrl" :preview-src-list="[previewUrl]" preview-teleported fit="contain" hide-on-click-modal />
      </div>
    </el-dialog>
  </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules, type UploadFile } from 'element-plus'
import { Search, Plus, Download, Picture, PictureFilled, Edit, Delete } from '@element-plus/icons-vue'
import {
  listWrongQuestions, createWrongQuestion, updateWrongQuestion, deleteWrongQuestion, updateMastery,
  loadWrongQuestionImage, exportWrongQuestions,
  type WrongQuestion, type WrongQuestionRequest, type WrongQuestionQuery
} from '../../api/wrongQuestions'
import PageHeader from '../../components/PageHeader.vue'
import { useSettingsStore } from '../../stores/settings'

const settings = useSettingsStore()
const list = ref<WrongQuestion[]>([])
const loading = ref(false)
const total = ref(0)
const query = reactive<WrongQuestionQuery>({ page: 1, size: 10 })

const dialogVisible = ref(false)
const editing = ref(false)
const editingId = ref<number | null>(null)
const saving = ref(false)
const formRef = ref<FormInstance>()
const imageFile = ref<File | null>(null)
const fileList = ref<UploadFile[]>([])
// Blob URL of the existing image shown inside the edit dialog (revoked on close/reset).
const editImageUrl = ref('')
// Blob URL + visibility for the standalone image preview dialog.
const previewVisible = ref(false)
const previewUrl = ref('')
const form = reactive<WrongQuestionRequest>({
  subject: '', title: '', content: '', answer: '', analysis: '', difficulty: 'MEDIUM'
})
const rules: FormRules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  subject: [{ required: true, message: '请输入科目', trigger: 'blur' }],
  difficulty: [{ required: true, message: '请选择难度', trigger: 'change' }]
}

function masteryType(s: string) {
  return s === 'MASTERED' ? 'success' : s === 'REVIEWING' ? 'warning' : 'info'
}
function masteryText(s: string) {
  return s === 'MASTERED' ? '已掌握' : s === 'REVIEWING' ? '复习中' : '未复习'
}
function masterySelectClass(s: string) {
  return s === 'MASTERED' ? 'is-mastered' : s === 'REVIEWING' ? 'is-reviewing' : 'is-unreviewed'
}
function difficultyText(s: string) {
  return s === 'EASY' ? '简单' : s === 'HARD' ? '困难' : '中等'
}

async function load() {
  loading.value = true
  try {
    const page = await listWrongQuestions(query)
    list.value = page.records
    total.value = page.total
  } catch (err: unknown) {
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

function resetForm() {
  Object.assign(form, {
    subject: settings.defaultSubject || '',
    title: '',
    content: '',
    answer: '',
    analysis: '',
    difficulty: 'MEDIUM'
  })
  imageFile.value = null
  fileList.value = []
  if (editImageUrl.value) {
    URL.revokeObjectURL(editImageUrl.value)
    editImageUrl.value = ''
  }
}

function openCreate() {
  editing.value = false
  editingId.value = null
  resetForm()
  dialogVisible.value = true
}

async function openEdit(row: WrongQuestion) {
  editing.value = true
  editingId.value = row.id
  Object.assign(form, {
    subject: row.subject, title: row.title, content: row.content || '', answer: row.answer || '',
    analysis: row.analysis || '', difficulty: row.difficulty
  })
  imageFile.value = null
  fileList.value = []
  if (editImageUrl.value) {
    URL.revokeObjectURL(editImageUrl.value)
  }
  editImageUrl.value = ''
  if (row.imageUrl) {
    try {
      editImageUrl.value = await loadWrongQuestionImage(row.id)
    } catch {
      // Existing image failed to load; the user can still upload a new one.
    }
  }
  dialogVisible.value = true
}

function onFile(file: UploadFile) {
  imageFile.value = file.raw ?? null
}
function onRemove() {
  imageFile.value = null
}

async function save() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  if (!form.content && !imageFile.value) {
    ElMessage.error('题目内容和图片不能同时为空')
    return
  }
  saving.value = true
  try {
    if (editing.value && editingId.value) {
      await updateWrongQuestion(editingId.value, form, imageFile.value)
      ElMessage.success('修改成功')
    } else {
      await createWrongQuestion(form, imageFile.value)
      ElMessage.success('添加成功')
    }
    dialogVisible.value = false
    load()
  } catch (err: unknown) {
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || '保存失败'
    ElMessage.error(message)
  } finally {
    saving.value = false
  }
}

async function viewImage(row: WrongQuestion) {
  try {
    if (previewUrl.value) URL.revokeObjectURL(previewUrl.value)
    previewUrl.value = await loadWrongQuestionImage(row.id)
    previewVisible.value = true
  } catch {
    ElMessage.error('图片加载失败')
  }
}

function onPreviewClose() {
  if (previewUrl.value) {
    URL.revokeObjectURL(previewUrl.value)
    previewUrl.value = ''
  }
}

function onEditClose() {
  imageFile.value = null
  fileList.value = []
  if (editImageUrl.value) {
    URL.revokeObjectURL(editImageUrl.value)
    editImageUrl.value = ''
  }
}

async function exportWrong() {
  try {
    await exportWrongQuestions(query.subject, query.masteryStatus)
    ElMessage.success('导出成功')
  } catch {
    ElMessage.error('导出失败')
  }
}

async function changeMastery(row: WrongQuestion, masteryStatus: string) {
  try {
    await updateMastery(row.id, masteryStatus)
    ElMessage.success('已更新掌握度')
    load()
  } catch (err: unknown) {
    ElMessage.error('更新失败')
  }
}

async function remove(row: WrongQuestion) {
  await ElMessageBox.confirm(`确定删除「${row.title}」吗？`, '提示', { type: 'warning' })
  try {
    await deleteWrongQuestion(row.id)
    ElMessage.success('删除成功')
    load()
  } catch (err: unknown) {
    ElMessage.error('删除失败')
  }
}

onMounted(async () => {
  if (!settings.loaded) await settings.load()
  load()
})
</script>

<style scoped>
.page { max-width: 1080px; }
.pager { margin-top: 16px; justify-content: flex-end; }
.action-buttons {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
  white-space: nowrap;
}
.mastery-select {
  width: 104px;
  flex: none;
}
.mastery-select :deep(.el-select__wrapper) {
  min-height: 28px;
  border-radius: var(--radius-pill);
  box-shadow: 0 0 0 1px var(--line) inset !important;
}
.mastery-select :deep(.el-select__suffix) {
  display: none;
}
.mastery-select :deep(.el-select__placeholder) {
  font-weight: 600;
}
.mastery-select.is-unreviewed :deep(.el-select__wrapper) {
  background: var(--ink-blue-soft) !important;
  box-shadow: 0 0 0 1px color-mix(in srgb, var(--ink-blue) 34%, transparent) inset !important;
}
.mastery-select.is-unreviewed :deep(.el-select__placeholder),
.mastery-select.is-unreviewed :deep(.el-select__caret) {
  color: var(--ink-blue) !important;
}
.mastery-select.is-reviewing :deep(.el-select__wrapper) {
  background: var(--gold-soft) !important;
  box-shadow: 0 0 0 1px color-mix(in srgb, var(--gold) 38%, transparent) inset !important;
}
.mastery-select.is-reviewing :deep(.el-select__placeholder),
.mastery-select.is-reviewing :deep(.el-select__caret) {
  color: var(--gold) !important;
}
.mastery-select.is-mastered :deep(.el-select__wrapper) {
  background: var(--lamp-soft) !important;
  box-shadow: 0 0 0 1px color-mix(in srgb, var(--lamp) 34%, transparent) inset !important;
}
.mastery-select.is-mastered :deep(.el-select__placeholder),
.mastery-select.is-mastered :deep(.el-select__caret) {
  color: var(--lamp) !important;
}
.action-buttons :deep(.el-button + .el-button) {
  margin-left: 0;
}
.current-image { margin-top: 10px; }
.current-image__label { display: block; font-size: 12px; color: var(--ink-faint); margin-bottom: 6px; }
.current-image__img { width: 160px; height: 120px; border: 1px solid var(--line); border-radius: 6px; }
.preview-wrap { display: flex; justify-content: center; }
.preview-wrap :deep(.el-image) { max-height: 60vh; }
</style>
