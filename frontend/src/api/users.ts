import { http, unwrap, type ApiResponse } from './http'

export interface UserProfile {
  id: number
  username: string
  nickname: string
  email: string
  avatar: string
  role: string
  status: string
}

export interface UpdateProfileRequest {
  nickname: string
  email?: string
}

export interface ChangePasswordRequest {
  oldPassword: string
  newPassword: string
}

export function getProfile() {
  return unwrap<UserProfile>(http.get<unknown, ApiResponse<UserProfile>>('/users/me'))
}

export function updateProfile(data: UpdateProfileRequest) {
  return unwrap<UserProfile>(http.put<unknown, ApiResponse<UserProfile>>('/users/me', data))
}

export function changePassword(data: ChangePasswordRequest) {
  return http.put<unknown, ApiResponse<void>>('/users/password', data)
}
