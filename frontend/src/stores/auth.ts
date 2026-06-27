import { defineStore } from 'pinia'

// Auth state is persisted to localStorage so a page refresh keeps the session.
// The token is sent as `Authorization: Bearer <token>` by the axios interceptor.
export const useAuthStore = defineStore('auth', {
  state: () => ({
    token: localStorage.getItem('accessToken') || '',
    role: localStorage.getItem('role') || '',
    nickname: localStorage.getItem('nickname') || ''
  }),
  actions: {
    setSession(token: string, role: string, nickname: string) {
      this.token = token
      this.role = role
      this.nickname = nickname
      localStorage.setItem('accessToken', token)
      localStorage.setItem('role', role)
      localStorage.setItem('nickname', nickname)
    },
    clear() {
      this.token = ''
      this.role = ''
      this.nickname = ''
      localStorage.removeItem('accessToken')
      localStorage.removeItem('role')
      localStorage.removeItem('nickname')
    }
  }
})
