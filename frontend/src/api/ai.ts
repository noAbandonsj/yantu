import { http, unwrap, type ApiResponse } from './http'
import { useAuthStore } from '../stores/auth'

export interface AiConversation {
  id: number
  title: string
  createdAt: string
  updatedAt: string
}

export interface ToolCallState {
  name: string
  args: Record<string, unknown>
  status: 'pending' | 'success' | 'error'
  result?: unknown
  error?: string
}

export interface AiMessage {
  id: number
  role: 'USER' | 'ASSISTANT' | 'SYSTEM'
  content: string
  // 前端运行时状态：思考过程
  thinking?: {
    text: string
    durationMs?: number
    collapsed: boolean
  }
  // 前端运行时状态：工具调用列表
  toolCalls?: ToolCallState[]
  attachmentType?: string
  attachmentPath?: string
  createdAt: string
}

export interface AiStreamEvent {
  type: 'thinking_start' | 'thinking' | 'thinking_end'
      | 'tool_call' | 'tool_result'
      | 'chunk' | 'done' | 'error'
  text?: string
  assistantMessage?: AiMessage
  toolResults?: unknown[]
  message?: string
  delta?: string
  durationMs?: number
  name?: string
  args?: Record<string, unknown>
  success?: boolean
  result?: unknown
}

export interface AiConfig {
  enabled: boolean
  provider: 'OPENAI_COMPATIBLE'
  baseUrl: string
  apiKeyMask?: string
  textModel: string
  visionModel: string
  timeoutSeconds: number
  maxImageSizeMb: number
}

export const listAiConversations = () =>
  unwrap<AiConversation[]>(http.get<unknown, ApiResponse<AiConversation[]>>('/ai/conversations'))

export const createAiConversation = (title?: string) =>
  unwrap<AiConversation>(http.post<unknown, ApiResponse<AiConversation>>('/ai/conversations', { title }))

export const listAiMessages = (id: number) =>
  unwrap<AiMessage[]>(http.get<unknown, ApiResponse<AiMessage[]>>(`/ai/conversations/${id}/messages`))

export const deleteAiConversation = (id: number) =>
  unwrap<null>(http.delete<unknown, ApiResponse<null>>(`/ai/conversations/${id}`))

export async function streamAiMessage(
  conversationId: number,
  content: string,
  image: File | undefined,
  callbacks: {
    onChunk?: (text: string) => void
    onDone?: (payload: AiStreamEvent) => void
    onError?: (message: string) => void
    onThinkingStart?: () => void
    onThinking?: (delta: string) => void
    onThinkingEnd?: (durationMs: number) => void
    onToolCall?: (name: string, args: Record<string, unknown>) => void
    onToolResult?: (name: string, success: boolean, result?: unknown) => void
  }
) {
  const form = new FormData()
  if (content) form.append('content', content)
  if (image) form.append('image', image)

  const auth = useAuthStore()
  const response = await fetch(`/api/ai/conversations/${conversationId}/messages`, {
    method: 'POST',
    headers: auth.token ? { Authorization: `Bearer ${auth.token}` } : undefined,
    body: form
  })

  if (response.status === 401) {
    auth.clear()
    location.href = '/login'
    return
  }
  if (!response.ok || !response.body) {
    const message = await response.text().catch(() => '')
    throw new Error(message || 'AI消息发送失败')
  }

  const reader = response.body.getReader()
  const decoder = new TextDecoder('utf-8')
  let buffer = ''

  async function dispatch(raw: string) {
    const data = raw
      .split(/\r?\n/)
      .filter((line) => line.startsWith('data:'))
      .map((line) => line.slice(5).trimStart())
      .join('\n')
    if (!data) return
    const payload = JSON.parse(data) as AiStreamEvent
    switch (payload.type) {
      case 'thinking_start':
        callbacks.onThinkingStart?.()
        return
      case 'thinking':
        callbacks.onThinking?.(payload.delta || '')
        return
      case 'thinking_end':
        callbacks.onThinkingEnd?.(payload.durationMs || 0)
        return
      case 'tool_call':
        callbacks.onToolCall?.(payload.name || '', payload.args || {})
        return
      case 'tool_result':
        callbacks.onToolResult?.(payload.name || '', payload.success ?? false, payload.result)
        return
      case 'chunk':
        callbacks.onChunk?.(payload.text || '')
        return
      case 'done':
        callbacks.onDone?.(payload)
        return
      case 'error':
        const message = payload.message || 'AI调用失败'
        callbacks.onError?.(message)
        throw new Error(message)
    }
  }

  while (true) {
    const { value, done } = await reader.read()
    if (done) break
    buffer += decoder.decode(value, { stream: true })
    let boundary = buffer.indexOf('\n\n')
    while (boundary >= 0) {
      const raw = buffer.slice(0, boundary)
      buffer = buffer.slice(boundary + 2)
      await dispatch(raw)
      boundary = buffer.indexOf('\n\n')
    }
  }
  buffer += decoder.decode()
  if (buffer.trim()) await dispatch(buffer)
}

export const getAdminAiConfig = () =>
  unwrap<AiConfig>(http.get<unknown, ApiResponse<AiConfig>>('/admin/ai-config'))

export const saveAdminAiConfig = (payload: AiConfig & { apiKey?: string }) =>
  unwrap<AiConfig>(http.put<unknown, ApiResponse<AiConfig>>('/admin/ai-config', payload))

export const testAdminAiConfig = () =>
  unwrap<boolean>(http.post<unknown, ApiResponse<boolean>>('/admin/ai-config/test'))
