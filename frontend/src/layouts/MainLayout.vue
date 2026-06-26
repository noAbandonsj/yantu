<template>
  <el-container class="main-layout">
    <el-aside width="220px" class="sidebar">
      <div class="logo">研途助手</div>
      <el-menu
        :default-active="activeMenu"
        :router="true"
        background-color="#304156"
        text-color="#bfcbd9"
        active-text-color="#409eff"
      >
        <el-menu-item index="/dashboard"><el-icon><Odometer /></el-icon><span>仪表盘</span></el-menu-item>
        <el-menu-item index="/plans"><el-icon><Document /></el-icon><span>学习计划</span></el-menu-item>
        <el-menu-item index="/checkin"><el-icon><Calendar /></el-icon><span>每日打卡</span></el-menu-item>
        <el-menu-item index="/pomodoro"><el-icon><Timer /></el-icon><span>番茄钟</span></el-menu-item>
        <el-menu-item index="/wrong-questions"><el-icon><EditPen /></el-icon><span>错题本</span></el-menu-item>
        <el-menu-item index="/resources"><el-icon><FolderOpened /></el-icon><span>资料中心</span></el-menu-item>
        <el-menu-item index="/resources/mine"><el-icon><Folder /></el-icon><span>我的资料</span></el-menu-item>
        <el-menu-item index="/statistics"><el-icon><DataLine /></el-icon><span>学习统计</span></el-menu-item>
        <el-sub-menu v-if="auth.role === 'ADMIN'" index="admin">
          <template #title><el-icon><Setting /></el-icon><span>管理后台</span></template>
          <el-menu-item index="/admin/dashboard">后台概览</el-menu-item>
          <el-menu-item index="/admin/users">用户管理</el-menu-item>
          <el-menu-item index="/admin/resources">资料审核</el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-aside>
    <el-container>
      <el-header class="header">
        <div class="header-left">{{ pageTitle }}</div>
        <el-dropdown @command="onCommand">
          <span class="user">{{ auth.nickname || '用户' }}<el-icon><CaretBottom /></el-icon></span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人资料</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>
      <el-main class="content"><router-view /></el-main>
    </el-container>
  </el-container>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  Odometer, Document, Calendar, Timer, EditPen, FolderOpened, Folder,
  DataLine, Setting, CaretBottom
} from '@element-plus/icons-vue'
import { useAuthStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()

const activeMenu = computed(() => route.path)
const pageTitle = computed(() => (route.meta.title as string) || (route.name as string) || '')

function onCommand(command: string) {
  if (command === 'profile') {
    router.push('/profile')
  } else if (command === 'logout') {
    auth.clear()
    router.push('/login')
  }
}
</script>

<style scoped>
.main-layout { height: 100vh; }
.sidebar { background: #304156; }
.logo {
  height: 60px; line-height: 60px; text-align: center;
  color: #fff; font-size: 18px; font-weight: 600;
}
.sidebar :deep(.el-menu) { border-right: none; }
.header {
  display: flex; align-items: center; justify-content: space-between;
  background: #fff; border-bottom: 1px solid #e6e6e6;
}
.header-left { font-size: 16px; font-weight: 600; color: #303133; }
.user { cursor: pointer; display: inline-flex; align-items: center; gap: 4px; color: #606266; }
.content { background: #f0f2f5; padding: 20px; overflow-y: auto; }
</style>
