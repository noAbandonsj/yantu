import { http, unwrap, type ApiResponse } from './http'

export interface AiConversation {
  id: number
  title: string
  createdAt: string
  updatedAt: string
}

export interface AiMessage {
  id: number
  role: 'USER' | 'ASSISTANT' | 'SYSTEM'
  content: string
  attachmentType?: string
  attachmentPath?: string
  createdAt: string
}

export interface AiAssistantResponse {
  assistantMessage: AiMessage
  toolResults: unknown[]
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

export function sendAiMessage(conversationId: number, content: string, image?: File) {
  const form = new FormData()
  if (content) form.append('content', content)
  if (image) form.append('image', image)
  return unwrap<AiAssistantResponse>(
    http.post<unknown, ApiResponse<AiAssistantResponse>>(`/ai/conversations/${conversationId}/messages`, form)
  )
}

export const getAdminAiConfig = () =>
  unwrap<AiConfig>(http.get<unknown, ApiResponse<AiConfig>>('/admin/ai-config'))

export const saveAdminAiConfig = (payload: AiConfig & { apiKey?: string }) =>
  unwrap<AiConfig>(http.put<unknown, ApiResponse<AiConfig>>('/admin/ai-config', payload))

export const testAdminAiConfig = () =>
  unwrap<boolean>(http.post<unknown, ApiResponse<boolean>>('/admin/ai-config/test'))
