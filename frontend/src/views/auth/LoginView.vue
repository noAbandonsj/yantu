<template>
  <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="onSubmit">
    <el-form-item label="用户名" prop="username">
      <el-input v-model="form.username" placeholder="请输入用户名" :prefix-icon="User" />
    </el-form-item>
    <el-form-item label="密码" prop="password">
      <el-input v-model="form.password" type="password" show-password placeholder="请输入密码" :prefix-icon="Lock" @keyup.enter="onSubmit" />
    </el-form-item>
    <el-form-item>
      <el-button type="primary" :loading="loading" style="width: 100%" @click="onSubmit">
        <el-icon><Right /></el-icon>
        <span>登录</span>
      </el-button>
    </el-form-item>
    <div class="form-footer">
      还没有账号？<router-link to="/register">立即注册</router-link>
    </div>
  </el-form>
</template>

<script setup lang="ts">
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { User, Lock, Right } from '@element-plus/icons-vue'
import { login } from '../../api/auth'
import { useAuthStore } from '../../stores/auth'

const router = useRouter()
const auth = useAuthStore()
const formRef = ref<FormInstance>()
const loading = ref(false)

const form = reactive({ username: '', password: '' })
const rules: FormRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function onSubmit() {
  if (!formRef.value) return
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return
  loading.value = true
  try {
    const data = await login({ username: form.username, password: form.password })
    auth.setSession(data.accessToken, data.role, data.nickname)
    ElMessage.success('登录成功')
    router.push('/dashboard')
  } catch (err: unknown) {
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || '登录失败'
    ElMessage.error(message)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.form-footer {
  text-align: center;
  font-size: var(--fs-sm);
  color: var(--ink-faint);
}
.form-footer a {
  color: var(--cinnabar);
}
</style>
