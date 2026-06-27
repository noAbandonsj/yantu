import { http, unwrap, type ApiResponse } from './http'

// Statistics API wrappers. Matches the backend contract from the migration plan:
//   GET /api/statistics/overview
//   GET /api/statistics/daily?days=7
//   GET /api/statistics/subjects?range=month
//   GET /api/statistics/checkins?days=30
//   GET /api/statistics/plans

export interface Overview {
  todayMinutes: number
  weekMinutes: number
  monthMinutes: number
  checkinStreak: number
  todayChecked: boolean
}

export interface DailyMinutes {
  date: string
  minutes: number
}

export interface SubjectMinutes {
  subject: string
  minutes: number
}

export interface DailyCheckin {
  date: string
  checked: boolean
}

export interface PlanProgress {
  planId: number
  title: string
  subject: string
  completedMinutes: number
  todayCompletedMinutes: number
  progressPercent: number
}

export function getOverview() {
  return unwrap<Overview>(http.get<unknown, ApiResponse<Overview>>('/statistics/overview'))
}

export function getDaily(days: number) {
  return unwrap<DailyMinutes[]>(
    http.get<unknown, ApiResponse<DailyMinutes[]>>('/statistics/daily', { params: { days } })
  )
}

export function getSubjects(range: string) {
  return unwrap<SubjectMinutes[]>(
    http.get<unknown, ApiResponse<SubjectMinutes[]>>('/statistics/subjects', { params: { range } })
  )
}

export function getCheckins(days: number) {
  return unwrap<DailyCheckin[]>(
    http.get<unknown, ApiResponse<DailyCheckin[]>>('/statistics/checkins', { params: { days } })
  )
}

export function getPlanProgress() {
  return unwrap<PlanProgress[]>(http.get<unknown, ApiResponse<PlanProgress[]>>('/statistics/plans'))
}
