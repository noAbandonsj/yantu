import { http, unwrap, type ApiResponse, type PageResponse } from './http'

// Resources contract:
//   GET    /api/resources
//   GET    /api/resources/mine
//   POST   /api/resources          (multipart)
//   GET    /api/resources/{id}/download
//   DELETE /api/resources/{id}

export interface ResourceItem {
  id: number
  title: string
  category: string
  description?: string
  originalName: string
  fileType: string
  fileSize: number
  uploaderId: number
  status: string
  rejectReason?: string
  downloadCount: number
  createdAt: string
}

export interface ResourceUploadRequest {
  title: string
  category: string
  description?: string
}

export interface ResourceQuery {
  page?: number
  size?: number
  keyword?: string
  category?: string
  status?: string
}

export function listApprovedResources(params: ResourceQuery) {
  return unwrap<PageResponse<ResourceItem>>(http.get<unknown, ApiResponse<PageResponse<ResourceItem>>>('/resources', { params }))
}

export function myResources(params: ResourceQuery) {
  return unwrap<PageResponse<ResourceItem>>(http.get<unknown, ApiResponse<PageResponse<ResourceItem>>>('/resources/mine', { params }))
}

export function uploadResource(data: ResourceUploadRequest, file: File) {
  const form = new FormData()
  form.append('title', data.title)
  form.append('category', data.category)
  if (data.description) form.append('description', data.description)
  form.append('file', file)
  return unwrap<ResourceItem>(http.post<unknown, ApiResponse<ResourceItem>>('/resources', form))
}

// Download opens the file in a new tab; auth header is carried by the browser
// only via same-origin cookie, so for JWT we trigger through a fetch + blob.
export async function downloadResource(id: number) {
  const res = await fetch(`/api/resources/${id}/download`, {
    headers: { Authorization: `Bearer ${localStorage.getItem('accessToken') || ''}` }
  })
  if (!res.ok) throw new Error('下载失败')
  const blob = await res.blob()
  const disposition = res.headers.get('content-disposition') || ''
  const match = /filename\*?=(?:UTF-8'')?([^;]+)/i.exec(disposition)
  const filename = match ? decodeURIComponent(match[1].replace(/["']/g, '')) : `resource-${id}`
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.click()
  URL.revokeObjectURL(url)
}

export function deleteResource(id: number) {
  return http.delete<unknown, ApiResponse<void>>(`/resources/${id}`)
}
