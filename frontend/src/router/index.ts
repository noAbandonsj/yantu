import { createRouter, createWebHistory, type RouteRecordRaw } from 'vue-router'
import { useAuthStore } from '../stores/auth'

const routes: RouteRecordRaw[] = [
  // Auth pages share the AuthLayout.
  {
    path: '/login',
    component: () => import('../layouts/AuthLayout.vue'),
    children: [{ path: '', name: 'login', component: () => import('../views/auth/LoginView.vue') }]
  },
  {
    path: '/register',
    component: () => import('../layouts/AuthLayout.vue'),
    children: [{ path: '', name: 'register', component: () => import('../views/auth/RegisterView.vue') }]
  },
  // Authenticated app pages share the MainLayout.
  {
    path: '/',
    component: () => import('../layouts/MainLayout.vue'),
    meta: { requiresAuth: true },
    children: [
      { path: '', redirect: '/dashboard' },
      {
        path: 'dashboard',
        name: 'dashboard',
        component: () => import('../views/dashboard/DashboardView.vue')
      },
      {
        path: 'ai-assistant',
        name: 'ai-assistant',
        component: () => import('../views/ai/AiAssistantView.vue')
      },
      {
        path: 'plans',
        name: 'plans',
        component: () => import('../views/plan/PlanListView.vue')
      },
      {
        path: 'checkin',
        name: 'checkin',
        component: () => import('../views/study/CheckinView.vue')
      },
      {
        path: 'pomodoro',
        name: 'pomodoro',
        component: () => import('../views/study/PomodoroView.vue')
      },
      {
        path: 'wrong-questions',
        name: 'wrong-questions',
        component: () => import('../views/wrong/WrongQuestionView.vue')
      },
      {
        path: 'resources',
        name: 'resources',
        component: () => import('../views/resource/ResourceListView.vue')
      },
      {
        path: 'resources/mine',
        name: 'resources-mine',
        component: () => import('../views/resource/MyResourcesView.vue')
      },
      {
        path: 'statistics',
        name: 'statistics',
        component: () => import('../views/statistics/StatisticsView.vue')
      },
      {
        path: 'settings',
        name: 'settings',
        component: () => import('../views/settings/SystemSettingsView.vue')
      },
      {
        path: 'profile',
        name: 'profile',
        component: () => import('../views/profile/ProfileView.vue')
      },
      {
        path: 'admin/dashboard',
        name: 'admin-dashboard',
        component: () => import('../views/admin/AdminDashboardView.vue'),
        meta: { requiresAdmin: true }
      },
      {
        path: 'admin/users',
        name: 'admin-users',
        component: () => import('../views/admin/AdminUsersView.vue'),
        meta: { requiresAdmin: true }
      },
      {
        path: 'admin/resources',
        name: 'admin-resources',
        component: () => import('../views/admin/AdminResourcesView.vue'),
        meta: { requiresAdmin: true }
      },
      {
        path: 'admin/ai-config',
        name: 'admin-ai-config',
        component: () => import('../views/admin/AdminAiConfigView.vue'),
        meta: { requiresAdmin: true }
      }
    ]
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/dashboard'
  }
]

export const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const auth = useAuthStore()
  if (to.meta.requiresAuth && !auth.token) return '/login'
  if (to.meta.requiresAdmin && auth.role !== 'ADMIN') return '/dashboard'
})
