import { http } from './http'
import type { LoginPayload, LoginResponse, RegisterPayload, UserView } from './types'

export function login(payload: LoginPayload) {
  return http.post<LoginResponse>('/auth/login', payload)
}

export function register(payload: RegisterPayload) {
  return http.post<UserView>('/auth/register', payload)
}

export function fetchMe() {
  return http.get<UserView>('/auth/me', undefined, { silent: true })
}

export function updateProfile(payload: { nickname?: string; phone?: string }) {
  return http.put<UserView>('/auth/me', payload)
}
