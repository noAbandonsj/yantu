import { http, unwrap, type ApiResponse } from './http'
import type { ThemeName } from '../stores/theme'

export type MusicId = 'none' | 'piano_spirited_away'
export type AiWrongQuestionSaveMode = 'DRAFT_CONFIRM' | 'AUTO_SAVE'

export interface SystemSettings {
  subjects: string[]
  defaultSubject: string
  musicId: MusicId
  musicEnabled: boolean
  defaultPomodoroMinutes: number
  theme: ThemeName
  aiWrongQuestionSaveMode: AiWrongQuestionSaveMode
}

export const defaultSettings: SystemSettings = {
  subjects: ['数学', '英语', '政治', '专业课'],
  defaultSubject: '数学',
  musicId: 'none',
  musicEnabled: false,
  defaultPomodoroMinutes: 25,
  theme: 'ink',
  aiWrongQuestionSaveMode: 'DRAFT_CONFIRM'
}

export const musicOptions: Array<{ id: MusicId; name: string; desc: string }> = [
  { id: 'none', name: '无音乐', desc: '进入系统后保持安静' },
  { id: 'piano_spirited_away', name: '千与千寻钢琴版', desc: '舒缓钢琴，适合放松' }
]

export function getSettings() {
  return unwrap<SystemSettings>(http.get<unknown, ApiResponse<SystemSettings>>('/settings'))
}

export function saveSettings(data: SystemSettings) {
  return unwrap<SystemSettings>(http.put<unknown, ApiResponse<SystemSettings>>('/settings', data))
}
