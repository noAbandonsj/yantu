<template>
  <div class="page">
    <PageHeader title="个人资料" subtitle="管理你的账号信息与密码" />
    <el-card shadow="never">
    <el-form ref="profileRef" :model="profileForm" :rules="profileRules" label-width="100px" style="max-width: 480px">
      <el-form-item label="用户名">
        <el-input :model-value="profile.username" disabled />
      </el-form-item>
      <el-form-item label="昵称" prop="nickname">
        <el-input v-model="profileForm.nickname" />
      </el-form-item>
      <el-form-item label="邮箱" prop="email">
        <el-input v-model="profileForm.email" placeholder="选填" />
      </el-form-item>
      <el-form-item label="角色">
        <el-tag>{{ profile.role === 'ADMIN' ? '管理员' : '学生' }}</el-tag>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="savingProfile" @click="saveProfile">
          <el-icon><DocumentChecked /></el-icon>
          <span>保存修改</span>
        </el-button>
      </el-form-item>
    </el-form>

    <el-divider>修改密码</el-divider>
    <el-form ref="pwdRef" :model="pwdForm" :rules="pwdRules" label-width="100px" style="max-width: 480px">
      <el-form-item label="原密码" prop="oldPassword">
        <el-input v-model="pwdForm.oldPassword" type="password" show-password />
      </el-form-item>
      <el-form-item label="新密码" prop="newPassword">
        <el-input v-model="pwdForm.newPassword" type="password" show-password />
      </el-form-item>
      <el-form-item label="确认密码" prop="confirmPassword">
        <el-input v-model="pwdForm.confirmPassword" type="password" show-password />
      </el-form-item>
      <el-form-item>
        <el-button type="primary" :loading="savingPwd" @click="savePassword">
          <el-icon><Lock /></el-icon>
          <span>修改密码</span>
        </el-button>
      </el-form-item>
    </el-form>
  </el-card>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, type FormInstance, type FormRules } from 'element-plus'
import { DocumentChecked, Lock } from '@element-plus/icons-vue'
import { getProfile, updateProfile, changePassword, type UserProfile } from '../../api/users'
import PageHeader from '../../components/PageHeader.vue'

const profileRef = ref<FormInstance>()
const pwdRef = ref<FormInstance>()
const profile = ref<UserProfile>({} as UserProfile)

const profileForm = reactive({ nickname: '', email: '' })
const pwdForm = reactive({ oldPassword: '', newPassword: '', confirmPassword: '' })
const savingProfile = ref(false)
const savingPwd = ref(false)

const profileRules: FormRules = {
  nickname: [{ required: true, message: '请输入昵称', trigger: 'blur' }],
  email: [{ type: 'email', message: '邮箱格式不正确', trigger: 'blur' }]
}

const pwdRules: FormRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 8, max: 30, message: '密码长度8-30位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请确认新密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== pwdForm.newPassword) callback(new Error('两次输入的密码不一致'))
        else callback()
      },
      trigger: 'blur'
    }
  ]
}

async function load() {
  try {
    profile.value = await getProfile()
    profileForm.nickname = profile.value.nickname
    profileForm.email = profile.value.email
  } catch (err: unknown) {
    ElMessage.error('加载资料失败')
  }
}

async function saveProfile() {
  if (!profileRef.value) return
  const valid = await profileRef.value.validate().catch(() => false)
  if (!valid) return
  savingProfile.value = true
  try {
    const updated = await updateProfile({ nickname: profileForm.nickname, email: profileForm.email || undefined })
    profile.value = updated
    ElMessage.success('保存成功')
  } catch (err: unknown) {
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || '保存失败'
    ElMessage.error(message)
  } finally {
    savingProfile.value = false
  }
}

async function savePassword() {
  if (!pwdRef.value) return
  const valid = await pwdRef.value.validate().catch(() => false)
  if (!valid) return
  savingPwd.value = true
  try {
    await changePassword({ oldPassword: pwdForm.oldPassword, newPassword: pwdForm.newPassword })
    ElMessage.success('密码修改成功')
    pwdRef.value.resetFields()
  } catch (err: unknown) {
    const message = (err as { response?: { data?: { message?: string } } })?.response?.data?.message || '修改失败'
    ElMessage.error(message)
  } finally {
    savingPwd.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.page { max-width: 720px; }
</style>
