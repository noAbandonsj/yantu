import { http, unwrap, type ApiResponse } from './http'

export interface LoginRequest {
  username: string
  password: string
}

export interface LoginResponse {
  accessToken: string
  userId: number
  username: string
  nickname: string
  role: string
}

export interface RegisterRequest {
  username: string
  password: string
  nickname: string
  email?: string
}

// The response interceptor unwraps `response.data`, so axios resolves to the
// full ApiResponse envelope. We call `unwrap` to hand callers just `data`.
export function login(data: LoginRequest) {
  return unwrap<LoginResponse>(http.post<unknown, ApiResponse<LoginResponse>>('/auth/login', data))
}

export function register(data: RegisterRequest) {
  return http.post<unknown, ApiResponse<void>>('/auth/register', data)
}
