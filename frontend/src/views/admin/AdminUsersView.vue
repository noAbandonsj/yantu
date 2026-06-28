<template>
  <div class="page">
    <PageHeader title="用户管理" subtitle="查看与启用 / 禁用平台用户" />
    <el-card shadow="never">

    <el-form inline>
      <el-form-item label="关键词">
        <el-input v-model="query.keyword" clearable placeholder="用户名/昵称" style="width: 200px" @change="load" />
      </el-form-item>
      <el-form-item label="状态">
        <el-select v-model="query.status" clearable style="width: 140px" @change="load">
          <el-option label="正常" value="ACTIVE" />
          <el-option label="已禁用" value="DISABLED" />
        </el-select>
      </el-form-item>
      <el-form-item><el-button @click="load">
        <el-icon><Search /></el-icon>
        <span>查询</span>
      </el-button></el-form-item>
    </el-form>

    <el-table :data="list" v-loading="loading" border stripe>
      <el-table-column prop="id" label="ID" width="70" />
      <el-table-column prop="username" label="用户名" width="140" />
      <el-table-column prop="nickname" label="昵称" width="140" />
      <el-table-column prop="email" label="邮箱" min-width="180" />
      <el-table-column prop="role" label="角色" width="100">
        <template #default="{ row }">
          <el-tag :type="row.role === 'ADMIN' ? 'danger' : ''">{{ row.role === 'ADMIN' ? '管理员' : '学生' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="status" label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 'ACTIVE' ? 'success' : 'info'">{{ row.status === 'ACTIVE' ? '正常' : '已禁用' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="lastLoginAt" label="最近登录" width="170">
        <template #default="{ row }">{{ row.lastLoginAt || '-' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="120" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="row.status === 'ACTIVE'"
            size="small"
            type="danger"
            :disabled="row.role === 'ADMIN'"
            @click="toggle(row, 'DISABLED')"
          >
            <el-icon><Close /></el-icon>
            <span>禁用</span>
          </el-button>
          <el-button v-else size="small" type="success" @click="toggle(row, 'ACTIVE')">
            <el-icon><Check /></el-icon>
            <span>启用</span>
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
  </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Check, Close } from '@element-plus/icons-vue'
import { adminUsers, updateUserStatus, type AdminUser, type AdminUserQuery } from '../../api/admin'
import PageHeader from '../../components/PageHeader.vue'

const list = ref<AdminUser[]>([])
const loading = ref(false)
const total = ref(0)
const query = reactive<AdminUserQuery>({ page: 1, size: 10 })

async function load() {
  loading.value = true
  try {
    const page = await adminUsers(query)
    list.value = page.records
    total.value = page.total
  } catch (err: unknown) {
    ElMessage.error('加载用户失败')
  } finally {
    loading.value = false
  }
}

async function toggle(row: AdminUser, status: 'ACTIVE' | 'DISABLED') {
  const action = status === 'DISABLED' ? '禁用' : '启用'
  await ElMessageBox.confirm(`确定${action}用户「${row.username}」吗？`, '提示', { type: 'warning' })
  try {
    await updateUserStatus(row.id, status)
    ElMessage.success(`${action}成功`)
    load()
  } catch (err: unknown) {
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || `${action}失败`
    ElMessage.error(message)
  }
}

onMounted(load)
</script>

<style scoped>
.page { max-width: 1080px; }
.pager { margin-top: 16px; justify-content: flex-end; }
</style>
