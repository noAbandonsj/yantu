import { http, unwrap, type ApiResponse, type PageResponse } from './http'

// Study records + timer + checkins. Matches the migration plan contract:
//   GET  /api/study-records/running
//   POST /api/study-records/timer/start
//   POST /api/study-records/timer/complete
//   POST /api/study-records/timer/cancel
//   POST /api/study-records/timer/pause
//   POST /api/study-records/timer/resume
//   POST /api/study-records/manual
//   POST /api/checkins
//   PUT  /api/checkins/{id}/remark
//   GET  /api/checkins/recent

export interface StudyRecord {
  id: number
  userId: number
  planId: number | null
  subject: string
  recordType: string
  status: string
  plannedMinutes: number | null
  startTime: string
  endTime: string | null
  durationMinutes: number | null
  pausedAt: string | null
  pausedSeconds: number
  studyDate: string
  remark?: string
}

export interface TimerStartRequest {
  planId?: number | null
  subject: string
  plannedMinutes: number
}

export interface ManualRecordRequest {
  planId?: number | null
  subject: string
  studyDate: string
  durationMinutes: number
  remark?: string
}

export interface CheckinRequest {
  remark?: string
}

export interface CheckinRecord {
  id: number
  checkinDate: string
  studyMinutes: number
  remark?: string
}

export function getRunning() {
  return unwrap<StudyRecord | null>(http.get<unknown, ApiResponse<StudyRecord | null>>('/study-records/running'))
}

export function startTimer(data: TimerStartRequest) {
  return unwrap<StudyRecord>(http.post<unknown, ApiResponse<StudyRecord>>('/study-records/timer/start', data))
}

export function completeTimer(recordId: number) {
  return unwrap<StudyRecord>(http.post<unknown, ApiResponse<StudyRecord>>('/study-records/timer/complete', { recordId }))
}

export function cancelTimer(recordId: number) {
  return unwrap<StudyRecord>(http.post<unknown, ApiResponse<StudyRecord>>('/study-records/timer/cancel', { recordId }))
}

export function pauseTimer(recordId: number) {
  return unwrap<StudyRecord>(http.post<unknown, ApiResponse<StudyRecord>>('/study-records/timer/pause', { recordId }))
}

export function resumeTimer(recordId: number) {
  return unwrap<StudyRecord>(http.post<unknown, ApiResponse<StudyRecord>>('/study-records/timer/resume', { recordId }))
}

export function manualRecord(data: ManualRecordRequest) {
  return unwrap<StudyRecord>(http.post<unknown, ApiResponse<StudyRecord>>('/study-records/manual', data))
}

export function checkin(data: CheckinRequest) {
  return unwrap<void>(http.post<unknown, ApiResponse<void>>('/checkins', data))
}

export function updateCheckinRemark(id: number, data: CheckinRequest) {
  return unwrap<void>(http.put<unknown, ApiResponse<void>>(`/checkins/${id}/remark`, data))
}

export function recentCheckins(days = 30) {
  return unwrap<CheckinRecord[]>(http.get<unknown, ApiResponse<CheckinRecord[]>>('/checkins/recent', { params: { days } }))
}

// Unused for now but keeps the page-response path available for record history.
export function listStudyRecords(params: Record<string, unknown>) {
  return unwrap<PageResponse<StudyRecord>>(http.get<unknown, ApiResponse<PageResponse<StudyRecord>>>('/study-records', { params }))
}
