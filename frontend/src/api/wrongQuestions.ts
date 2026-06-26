import { http, unwrap, type ApiResponse, type PageResponse } from './http'

// Wrong questions contract:
//   GET    /api/wrong-questions
//   POST   /api/wrong-questions          (multipart: request fields + optional image)
//   PUT    /api/wrong-questions/{id}     (multipart)
//   DELETE /api/wrong-questions/{id}
//   PATCH  /api/wrong-questions/{id}/mastery

export interface WrongQuestion {
  id: number
  userId: number
  subject: string
  title: string
  content?: string
  answer?: string
  analysis?: string
  imageUrl?: string
  masteryStatus: string
  difficulty: string
  createdAt: string
}

export interface WrongQuestionRequest {
  subject: string
  title: string
  content?: string
  answer?: string
  analysis?: string
  imageUrl?: string
  difficulty: string
}

export interface WrongQuestionQuery {
  page?: number
  size?: number
  subject?: string
  masteryStatus?: string
  keyword?: string
}

export function listWrongQuestions(params: WrongQuestionQuery) {
  return unwrap<PageResponse<WrongQuestion>>(http.get<unknown, ApiResponse<PageResponse<WrongQuestion>>>('/wrong-questions', { params }))
}

export function createWrongQuestion(data: WrongQuestionRequest, image?: File | null) {
  const form = buildForm(data, image)
  return unwrap<WrongQuestion>(http.post<unknown, ApiResponse<WrongQuestion>>('/wrong-questions', form))
}

export function updateWrongQuestion(id: number, data: WrongQuestionRequest, image?: File | null) {
  const form = buildForm(data, image)
  return unwrap<WrongQuestion>(http.put<unknown, ApiResponse<WrongQuestion>>(`/wrong-questions/${id}`, form))
}

export function deleteWrongQuestion(id: number) {
  return http.delete<unknown, ApiResponse<void>>(`/wrong-questions/${id}`)
}

export function updateMastery(id: number, masteryStatus: string) {
  return unwrap<WrongQuestion>(http.patch<unknown, ApiResponse<WrongQuestion>>(`/wrong-questions/${id}/mastery`, { masteryStatus }))
}

function buildForm(data: WrongQuestionRequest, image?: File | null): FormData {
  const form = new FormData()
  form.append('subject', data.subject)
  form.append('title', data.title)
  form.append('difficulty', data.difficulty)
  if (data.content) form.append('content', data.content)
  if (data.answer) form.append('answer', data.answer)
  if (data.analysis) form.append('analysis', data.analysis)
  if (image) form.append('image', image)
  return form
}
