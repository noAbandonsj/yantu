<template>
  <div class="auth">
    <aside class="auth__aside">
      <div class="auth__brand">
        <SealMark :size="44" text="研" tone="cinnabar" />
        <span class="auth__brandname t-display">研途</span>
      </div>
      <div class="auth__thesis">
        <p class="auth__line">路是脚踏出来的，</p>
        <p class="auth__line auth__line--accent">历史是人写出来的。</p>
        <p class="auth__meta">研途之上，每一步都算数。</p>
      </div>
      <div class="auth__footer">
        <span class="auth__dot" />
        <span>考研学习管理平台</span>
      </div>
    </aside>

    <main class="auth__main">
      <div class="auth__card">
        <header class="auth__head">
          <h1 class="auth__title t-display">{{ title }}</h1>
          <p class="auth__subtitle">{{ subtitle }}</p>
        </header>
        <router-view />
      </div>
    </main>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import SealMark from '../components/SealMark.vue'

const route = useRoute()
const isRegister = computed(() => route.path.includes('register'))
const title = computed(() => (isRegister.value ? '开启研途' : '欢迎回来'))
const subtitle = computed(() =>
  isRegister.value ? '注册账号，开始你的考研学习管理' : '登录账号，继续今日的学习'
)
</script>

<style scoped>
.auth {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 1.1fr 1fr;
  background: var(--paper);
}
.auth__aside {
  position: relative;
  background: var(--paper-2);
  border-right: 1px solid var(--line);
  padding: 48px 56px;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  overflow: hidden;
}
/* Faint paper grain via layered radial gradients. */
.auth__aside::before {
  content: '';
  position: absolute;
  inset: 0;
  background-image:
    radial-gradient(circle at 20% 30%, rgba(184, 58, 43, 0.04), transparent 40%),
    radial-gradient(circle at 80% 70%, rgba(47, 93, 80, 0.05), transparent 45%);
  pointer-events: none;
}
.auth__brand {
  display: flex;
  align-items: center;
  gap: 14px;
  position: relative;
}
.auth__brandname {
  font-size: 26px;
  color: var(--ink);
  letter-spacing: 0.06em;
}
.auth__thesis {
  position: relative;
  max-width: 360px;
}
.auth__line {
  font-family: var(--font-display);
  font-size: 30px;
  line-height: 1.5;
  color: var(--ink-soft);
  margin: 0;
  font-weight: 500;
}
.auth__line--accent {
  color: var(--cinnabar);
  font-weight: 700;
}
.auth__meta {
  margin-top: 18px;
  font-size: var(--fs-sm);
  color: var(--ink-faint);
  letter-spacing: 0.04em;
}
.auth__footer {
  position: relative;
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--fs-xs);
  color: var(--ink-faint);
  letter-spacing: 0.1em;
}
.auth__dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--cinnabar);
}
.auth__main {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 32px;
}
.auth__card {
  width: 100%;
  max-width: 380px;
}
.auth__head {
  margin-bottom: 28px;
}
.auth__title {
  margin: 0;
  font-size: 26px;
  color: var(--ink);
}
.auth__subtitle {
  margin: 6px 0 0;
  color: var(--ink-faint);
  font-size: var(--fs-sm);
}

@media (max-width: 860px) {
  .auth {
    grid-template-columns: 1fr;
  }
  .auth__aside {
    padding: 32px 28px;
    gap: 24px;
  }
  .auth__line {
    font-size: 22px;
  }
}
</style>
