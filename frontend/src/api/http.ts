import axios, { type AxiosResponse } from 'axios'
import { useAuthStore } from '../stores/auth'

// Standard backend envelope: { code, message, data, traceId }.
export interface ApiResponse<T> {
  code: number
  message: string
  data: T
  traceId: string | null
}

// Paginated list envelope.
export interface PageResponse<T> {
  records: T[]
  page: number
  size: number
  total: number
}

export const http = axios.create({
  baseURL: '/api',
  timeout: 10000
})

http.interceptors.request.use((config) => {
  const auth = useAuthStore()
  if (auth.token) {
    config.headers.Authorization = `Bearer ${auth.token}`
  }
  return config
})

http.interceptors.response.use(
  (response) => response.data,
  (error) => {
    if (error.response?.status === 401) {
      useAuthStore().clear()
      location.href = '/login'
    }
    return Promise.reject(error)
  }
)

// Helper: the response interceptor unwraps `response.data` so axios resolves to
// the full envelope. Use `unwrap` in API modules to return just the `data` field.
export function unwrap<T>(promise: Promise<ApiResponse<T>>): Promise<T> {
  return promise.then((envelope) => envelope.data)
}

// Re-export for modules that need the raw type.
export type { AxiosResponse }
