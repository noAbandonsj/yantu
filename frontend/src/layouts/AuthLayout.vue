<template>
  <div class="auth-layout">
    <div class="auth-card">
      <h1 class="auth-title">研途助手</h1>
      <p class="auth-subtitle">考研学习管理平台</p>
      <router-view />
    </div>
  </div>
</template>

<script setup lang="ts"></script>

<style scoped>
.auth-layout {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
}
.auth-card {
  width: 380px;
  padding: 40px 32px;
  background: #fff;
  border-radius: 12px;
  box-shadow: 0 12px 40px rgba(0, 0, 0, 0.15);
}
.auth-title {
  margin: 0;
  text-align: center;
  font-size: 26px;
  color: #303133;
}
.auth-subtitle {
  margin: 8px 0 24px;
  text-align: center;
  color: #909399;
  font-size: 13px;
}
</style>
