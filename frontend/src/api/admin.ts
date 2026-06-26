import { http, unwrap, type ApiResponse, type PageResponse } from './http'
import type { ResourceItem } from './resources'

// Admin contract:
//   GET   /api/admin/dashboard
//   GET   /api/admin/users
//   PATCH /api/admin/users/{id}/status
//   GET   /api/admin/resources
//   PATCH /api/admin/resources/{id}/status

export interface AdminDashboard {
  userCount: number
  resourceCount: number
  pendingResourceCount: number
  totalStudyMinutes: number
}

export interface AdminUser {
  id: number
  username: string
  nickname: string
  email: string
  avatar: string
  role: string
  status: string
  lastLoginAt: string | null
  createdAt: string
}

export interface AdminUserQuery {
  page?: number
  size?: number
  keyword?: string
  status?: string
}

export function adminDashboard() {
  return unwrap<AdminDashboard>(http.get<unknown, ApiResponse<AdminDashboard>>('/admin/dashboard'))
}

export function adminUsers(params: AdminUserQuery) {
  return unwrap<PageResponse<AdminUser>>(http.get<unknown, ApiResponse<PageResponse<AdminUser>>>('/admin/users', { params }))
}

export function updateUserStatus(id: number, status: 'ACTIVE' | 'DISABLED') {
  return unwrap<void>(http.patch<unknown, ApiResponse<void>>(`/admin/users/${id}/status`, { status }))
}

export function adminResources(params: Record<string, unknown>) {
  return unwrap<PageResponse<ResourceItem>>(http.get<unknown, ApiResponse<PageResponse<ResourceItem>>>('/admin/resources', { params }))
}

export function reviewResource(
  id: number,
  status: 'APPROVED' | 'REJECTED' | 'OFFLINE',
  rejectReason?: string
) {
  return unwrap<ResourceItem>(
    http.patch<unknown, ApiResponse<ResourceItem>>(`/admin/resources/${id}/status`, { status, rejectReason })
  )
}
