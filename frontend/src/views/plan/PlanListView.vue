<template>
  <div class="page">
    <PageHeader title="学习计划" subtitle="规划每日目标，把长路拆成可走的步">
      <template #actions>
        <el-button type="primary" @click="openCreate">新建计划</el-button>
      </template>
    </PageHeader>
    <el-card shadow="never">

    <el-form inline>
      <el-form-item label="状态">
        <el-select v-model="query.status" clearable placeholder="全部" style="width: 140px" @change="load">
          <el-option label="进行中" value="ACTIVE" />
          <el-option label="已暂停" value="PAUSED" />
          <el-option label="已完成" value="COMPLETED" />
        </el-select>
      </el-form-item>
      <el-form-item label="科目">
        <el-select
          v-model="query.subject"
          clearable
          filterable
          allow-create
          placeholder="科目"
          style="width: 160px"
          @change="load"
        >
          <el-option v-for="subject in settings.subjects" :key="subject" :label="subject" :value="subject" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button @click="load">查询</el-button>
      </el-form-item>
    </el-form>

    <el-table :data="plans" v-loading="loading" border stripe>
      <el-table-column prop="title" label="标题" min-width="140" />
      <el-table-column prop="subject" label="科目" width="100" />
      <el-table-column prop="dailyTargetMinutes" label="每日目标" width="100">
        <template #default="{ row }">{{ row.dailyTargetMinutes }} 分钟</template>
      </el-table-column>
      <el-table-column prop="startDate" label="开始日期" width="120" />
      <el-table-column prop="targetDate" label="目标日期" width="120" />
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="statusType(row.status)">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="240" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" :disabled="row.status === 'COMPLETED'" @click="changeStatus(row, 'COMPLETED')">完成</el-button>
          <el-button size="small" type="danger" @click="remove(row)">删除</el-button>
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

    <el-dialog v-model="dialogVisible" :title="editing ? '编辑计划' : '新建计划'" width="520px">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="标题" prop="title"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="科目" prop="subject">
          <el-select v-model="form.subject" filterable allow-create>
            <el-option v-for="subject in settings.subjects" :key="subject" :label="subject" :value="subject" />
          </el-select>
        </el-form-item>
        <el-form-item label="每日目标" prop="dailyTargetMinutes">
          <el-input-number v-model="form.dailyTargetMinutes" :min="1" :max="1440" />
          <span class="unit">分钟</span>
        </el-form-item>
        <el-form-item label="开始日期" prop="startDate"><el-date-picker v-model="form.startDate" type="date" value-format="YYYY-MM-DD" /></el-form-item>
        <el-form-item label="目标日期" prop="targetDate"><el-date-picker v-model="form.targetDate" type="date" value-format="YYYY-MM-DD" /></el-form-item>
        <el-form-item label="备注"><el-input v-model="form.remark" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">确定</el-button>
      </template>
    </el-dialog>
  </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox, type FormInstance, type FormRules } from 'element-plus'
import {
  listPlans, createPlan, updatePlan, deletePlan, updatePlanStatus,
  type Plan, type PlanRequest, type PlanQuery
} from '../../api/plans'
import PageHeader from '../../components/PageHeader.vue'
import { useSettingsStore } from '../../stores/settings'

const settings = useSettingsStore()
const plans = ref<Plan[]>([])
const loading = ref(false)
const total = ref(0)
const query = reactive<PlanQuery>({ page: 1, size: 10, status: undefined, subject: undefined })

const dialogVisible = ref(false)
const editing = ref(false)
const saving = ref(false)
const formRef = ref<FormInstance>()
const editingId = ref<number | null>(null)
const form = reactive<PlanRequest>({
  title: '', subject: '', dailyTargetMinutes: 60,
  startDate: '', targetDate: '', remark: ''
})
const rules: FormRules = {
  title: [{ required: true, message: '请输入标题', trigger: 'blur' }],
  subject: [{ required: true, message: '请输入科目', trigger: 'blur' }],
  dailyTargetMinutes: [{ required: true, message: '请输入每日目标', trigger: 'blur' }],
  startDate: [{ required: true, message: '请选择开始日期', trigger: 'change' }],
  targetDate: [{ required: true, message: '请选择目标日期', trigger: 'change' }]
}

function statusType(status: string) {
  return status === 'ACTIVE' ? 'success' : status === 'PAUSED' ? 'warning' : 'info'
}
function statusText(status: string) {
  return status === 'ACTIVE' ? '进行中' : status === 'PAUSED' ? '已暂停' : '已完成'
}

async function load() {
  loading.value = true
  try {
    const page = await listPlans(query)
    plans.value = page.records
    total.value = page.total
  } catch (err: unknown) {
    ElMessage.error('加载失败')
  } finally {
    loading.value = false
  }
}

function openCreate() {
  editing.value = false
  editingId.value = null
  Object.assign(form, {
    title: '',
    subject: settings.defaultSubject || '',
    dailyTargetMinutes: 60,
    startDate: '',
    targetDate: '',
    remark: ''
  })
  dialogVisible.value = true
}

function openEdit(row: Plan) {
  editing.value = true
  editingId.value = row.id
  Object.assign(form, {
    title: row.title, subject: row.subject, dailyTargetMinutes: row.dailyTargetMinutes,
    startDate: row.startDate, targetDate: row.targetDate, remark: row.remark || ''
  })
  dialogVisible.value = true
}

async function save() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  if (form.startDate > form.targetDate) {
    ElMessage.error('开始日期不能晚于目标日期')
    return
  }
  saving.value = true
  try {
    if (editing.value && editingId.value) {
      await updatePlan(editingId.value, form)
      ElMessage.success('修改成功')
    } else {
      await createPlan(form)
      ElMessage.success('创建成功')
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

async function changeStatus(row: Plan, status: string) {
  try {
    await updatePlanStatus(row.id, status)
    ElMessage.success('状态已更新')
    load()
  } catch (err: unknown) {
    ElMessage.error('操作失败')
  }
}

async function remove(row: Plan) {
  await ElMessageBox.confirm(`确定删除计划「${row.title}」吗？`, '提示', { type: 'warning' })
  try {
    await deletePlan(row.id)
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
.unit { margin-left: 8px; color: var(--ink-faint); }
</style>
