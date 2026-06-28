<template>
  <el-container class="main-layout">
    <el-aside :width="sidebarWidth" class="sidebar">
      <div class="brand">
        <SealMark :size="34" text="研" tone="cinnabar" />
        <div class="brand__text" v-show="!collapsed">
          <span class="brand__name t-display">研途</span>
          <span class="brand__sub">考研学习管理</span>
        </div>
      </div>
      <el-menu
        :default-active="activeMenu"
        :router="true"
        :collapse="collapsed"
        class="side-menu"
      >
        <el-menu-item index="/dashboard"><el-icon><Odometer /></el-icon><template #title>首页</template></el-menu-item>
        <el-menu-item index="/ai-assistant"><el-icon><MagicStick /></el-icon><template #title>AI 助手</template></el-menu-item>
        <el-menu-item index="/plans"><el-icon><Document /></el-icon><template #title>学习计划</template></el-menu-item>
        <el-menu-item index="/checkin"><el-icon><Calendar /></el-icon><template #title>每日打卡</template></el-menu-item>
        <el-menu-item index="/pomodoro"><el-icon><Timer /></el-icon><template #title>番茄钟</template></el-menu-item>
        <el-menu-item index="/wrong-questions"><el-icon><EditPen /></el-icon><template #title>错题本</template></el-menu-item>
        <el-menu-item index="/resources"><el-icon><FolderOpened /></el-icon><template #title>资料中心</template></el-menu-item>
        <el-menu-item index="/resources/mine"><el-icon><Folder /></el-icon><template #title>我的资料</template></el-menu-item>
        <el-menu-item index="/statistics"><el-icon><DataLine /></el-icon><template #title>学习统计</template></el-menu-item>
        <el-menu-item index="/settings"><el-icon><Setting /></el-icon><template #title>系统设置</template></el-menu-item>
        <el-sub-menu v-if="auth.role === 'ADMIN'" index="admin">
          <template #title><el-icon><Setting /></el-icon><span>管理后台</span></template>
          <el-menu-item index="/admin/dashboard">后台概览</el-menu-item>
          <el-menu-item index="/admin/users">用户管理</el-menu-item>
          <el-menu-item index="/admin/resources">资料审核</el-menu-item>
          <el-menu-item index="/admin/ai-config">AI 配置</el-menu-item>
        </el-sub-menu>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header__left">
          <el-icon class="header__collapse" @click="collapsed = !collapsed">
            <Fold v-if="!collapsed" />
            <Expand v-else />
          </el-icon>
        </div>
        <div class="header__right">
          <PomodoroPill />
          <el-tooltip v-if="musicBlocked" content="播放背景音乐" placement="bottom">
            <el-button class="icon-btn" circle @click="retryFromUserGesture">
              <el-icon><Headset /></el-icon>
            </el-button>
          </el-tooltip>
          <el-tooltip content="主题与外观" placement="bottom">
            <el-button class="icon-btn" circle @click="themeDrawer = true">
              <el-icon><Brush /></el-icon>
            </el-button>
          </el-tooltip>
          <el-dropdown @command="onCommand">
            <span class="user">
              <span class="user__avatar">{{ avatarChar }}</span>
              <span class="user__name">{{ auth.nickname || '用户' }}</span>
              <el-icon><CaretBottom /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人资料</el-dropdown-item>
                <el-dropdown-item command="settings">系统设置</el-dropdown-item>
                <el-dropdown-item command="theme" divided>主题与外观</el-dropdown-item>
                <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>
      <el-main class="content">
        <router-view />
      </el-main>
    </el-container>

    <ThemeDrawer v-model="themeDrawer" />
  </el-container>
</template>

<script setup lang="ts">
import { computed, ref, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  Odometer, Document, Calendar, Timer, EditPen, FolderOpened, Folder,
  DataLine, Setting, CaretBottom, Fold, Expand, Brush, Headset, MagicStick
} from '@element-plus/icons-vue'
import { useAuthStore } from '../stores/auth'
import { useSettingsStore } from '../stores/settings'
import SealMark from '../components/SealMark.vue'
import ThemeDrawer from '../components/ThemeDrawer.vue'
import PomodoroPill from '../components/PomodoroPill.vue'
import { usePomodoro } from '../composables/usePomodoro'
import { useBackgroundMusic } from '../composables/useBackgroundMusic'

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const settings = useSettingsStore()
const {
  blocked: musicBlocked,
  play: playMusic,
  stop: stopMusic,
  retryFromUserGesture
} = useBackgroundMusic()

const collapsed = ref(false)
const themeDrawer = ref(false)

const { loadRunning, stopTick } = usePomodoro()
onMounted(async () => {
  loadRunning()
  await settings.load()
  playMusic()
})
onUnmounted(() => {
  stopTick()
  stopMusic()
})

const sidebarWidth = computed(() => (collapsed.value ? '64px' : '220px'))
const activeMenu = computed(() => route.path)
const avatarChar = computed(() => (auth.nickname || '用').charAt(0))

function onCommand(command: string) {
  if (command === 'profile') router.push('/profile')
  else if (command === 'settings') router.push('/settings')
  else if (command === 'theme') router.push('/settings')
  else if (command === 'logout') {
    stopMusic()
    auth.clear()
    router.push('/login')
  }
}
</script>

<style scoped>
.main-layout {
  height: 100vh;
}
.sidebar {
  background: var(--paper-2);
  border-right: 1px solid var(--line);
  transition: width 0.2s ease;
  overflow-x: hidden;
}
.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  height: 60px;
  padding: 0 16px;
  border-bottom: 1px solid var(--line);
  overflow: hidden;
}
.brand__text {
  display: flex;
  flex-direction: column;
  line-height: 1.1;
  white-space: nowrap;
}
.brand__name {
  font-size: 19px;
  color: var(--ink);
  letter-spacing: 0.04em;
}
.brand__sub {
  font-size: 11px;
  color: var(--ink-faint);
  letter-spacing: 0.1em;
}
.side-menu {
  padding-top: 8px;
  border-right: none;
}
.side-menu:not(.el-menu--collapse) {
  width: 220px;
}
.header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: var(--surface);
  border-bottom: 1px solid var(--line);
  height: 60px;
  padding: 0 20px 0 16px;
}
.header__left {
  display: flex;
  align-items: center;
  gap: 12px;
  min-width: 0;
}
.header__collapse {
  font-size: 18px;
  color: var(--ink-faint);
  cursor: pointer;
  padding: 6px;
  border-radius: var(--radius);
  transition: background 0.15s ease, color 0.15s ease;
}
.header__collapse:hover {
  background: var(--surface-2);
  color: var(--ink);
}
.header__right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.icon-btn {
  border: 1px solid var(--line) !important;
  background: var(--surface) !important;
  color: var(--ink-soft) !important;
}
.icon-btn:hover {
  color: var(--cinnabar) !important;
  border-color: var(--cinnabar) !important;
}
.user {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  padding: 4px 8px 4px 4px;
  border-radius: var(--radius-pill);
  transition: background 0.15s ease;
}
.user:hover {
  background: var(--surface-2);
}
.user__avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: var(--cinnabar);
  color: #fdf6f0;
  font-size: 13px;
  font-weight: 600;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex: none;
}
.user__name {
  font-size: var(--fs-sm);
  color: var(--ink-soft);
}
.content {
  background: var(--paper);
  padding: 24px;
  overflow-y: auto;
}
</style>
