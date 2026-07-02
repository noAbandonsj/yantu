import { http, unwrap, type ApiResponse, type PageResponse } from './http'

export type PrivatePublishStatus = 'UNPUBLISHED' | 'PENDING' | 'APPROVED' | 'REJECTED' | 'OFFLINE'

export interface PrivateResourceItem {
  id: number
  title: string
  category: string
  description?: string
  originalName: string
  fileType: string
  fileSize: number
  publishStatus: PrivatePublishStatus
  rejectReason?: string
  createdAt: string
}

export interface PrivateResourceQuery {
  page?: number
  size?: number
  keyword?: string
  category?: string
  publishStatus?: PrivatePublishStatus | ''
}

export interface PrivateResourceUploadRequest {
  title: string
  category: string
  description?: string
}

export interface PrivateResourcePublishRequest {
  title: string
  category: string
  description?: string
}

export function listPrivateResources(params: PrivateResourceQuery) {
  return unwrap<PageResponse<PrivateResourceItem>>(http.get<unknown, ApiResponse<PageResponse<PrivateResourceItem>>>('/private-resources', { params }))
}

export function uploadPrivateResource(data: PrivateResourceUploadRequest, file: File) {
  const form = new FormData()
  form.append('title', data.title)
  form.append('category', data.category)
  if (data.description) form.append('description', data.description)
  form.append('file', file)
  return unwrap<PrivateResourceItem>(http.post<unknown, ApiResponse<PrivateResourceItem>>('/private-resources', form))
}

export async function downloadPrivateResource(id: number) {
  const res = await fetch(`/api/private-resources/${id}/download`, {
    headers: { Authorization: `Bearer ${localStorage.getItem('accessToken') || ''}` }
  })
  if (!res.ok) throw new Error('下载失败')
  const blob = await res.blob()
  const disposition = res.headers.get('content-disposition') || ''
  const match = /filename\*?=(?:UTF-8'')?([^;]+)/i.exec(disposition)
  const filename = match ? decodeURIComponent(match[1].replace(/["']/g, '')) : `private-resource-${id}`
  const url = URL.createObjectURL(blob)
  const a = document.createElement('a')
  a.href = url
  a.download = filename
  a.click()
  URL.revokeObjectURL(url)
}

export function deletePrivateResource(id: number) {
  return unwrap<void>(http.delete<unknown, ApiResponse<void>>(`/private-resources/${id}`))
}

export function requestPrivateResourcePublish(id: number, data: PrivateResourcePublishRequest) {
  return unwrap<PrivateResourceItem>(http.post<unknown, ApiResponse<PrivateResourceItem>>(`/private-resources/${id}/publish-requests`, data))
}
