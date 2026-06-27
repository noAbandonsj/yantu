import { http, unwrap, type ApiResponse } from './http'
import type { ThemeName } from '../stores/theme'

export type MusicId = 'none' | 'rain' | 'lofi' | 'library'

export interface SystemSettings {
  subjects: string[]
  defaultSubject: string
  musicId: MusicId
  musicEnabled: boolean
  defaultPomodoroMinutes: number
  theme: ThemeName
}

export const defaultSettings: SystemSettings = {
  subjects: ['数学', '英语', '政治', '专业课'],
  defaultSubject: '数学',
  musicId: 'none',
  musicEnabled: false,
  defaultPomodoroMinutes: 25,
  theme: 'ink'
}

export const musicOptions: Array<{ id: MusicId; name: string; desc: string }> = [
  { id: 'none', name: '无音乐', desc: '进入系统后保持安静' },
  { id: 'rain', name: '雨声自习室', desc: '低频雨声，适合长时间阅读' },
  { id: 'lofi', name: '轻音乐专注', desc: '柔和节拍，适合刷题' },
  { id: 'library', name: '图书馆白噪音', desc: '轻微环境声，适合背诵' }
]

export function getSettings() {
  return unwrap<SystemSettings>(http.get<unknown, ApiResponse<SystemSettings>>('/settings'))
}

export function saveSettings(data: SystemSettings) {
  return unwrap<SystemSettings>(http.put<unknown, ApiResponse<SystemSettings>>('/settings', data))
}
