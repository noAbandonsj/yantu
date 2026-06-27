import { http, unwrap, type ApiResponse, type PageResponse } from './http'

export interface Plan {
  id: number
  userId: number
  title: string
  subject: string
  dailyTargetMinutes: number
  status: string
  remark?: string
  completedMinutes: number
  todayCompletedMinutes: number
  progressPercent: number
}

export interface PlanRequest {
  title: string
  subject: string
  dailyTargetMinutes: number
  remark?: string
}

export interface PlanQuery {
  page?: number
  size?: number
  status?: string
  subject?: string
}

export function listPlans(params: PlanQuery) {
  return unwrap<PageResponse<Plan>>(http.get<unknown, ApiResponse<PageResponse<Plan>>>('/plans', { params }))
}

export function createPlan(data: PlanRequest) {
  return unwrap<Plan>(http.post<unknown, ApiResponse<Plan>>('/plans', data))
}

export function updatePlan(id: number, data: PlanRequest) {
  return unwrap<Plan>(http.put<unknown, ApiResponse<Plan>>(`/plans/${id}`, data))
}

export function deletePlan(id: number) {
  return http.delete<unknown, ApiResponse<void>>(`/plans/${id}`)
}

export function updatePlanStatus(id: number, status: string) {
  return unwrap<Plan>(http.patch<unknown, ApiResponse<Plan>>(`/plans/${id}/status`, { status }))
}
