import { http } from './http'
import type { ClaimView, PageQuery, PageResult, UserView } from './types'

export function fetchAdminOverview() {
  return http.get<Record<string, any>>('/admin/overview')
}

export function listAdminClaims(params: PageQuery & { status?: string }) {
  return http.get<PageResult<ClaimView>>('/admin/claims', params)
}

export function listAdminUsers(params: PageQuery & { keyword?: string }) {
  return http.get<PageResult<UserView>>('/admin/users', params)
}

export function updateUserRole(id: number, role: string) {
  return http.patch<UserView>(`/admin/users/${id}/role`, { role })
}

export function fetchDeadTasks(limit = 20) {
  return http.get<{ count: number; items: string[] }>('/admin/tasks/dead', { limit })
}

export function requeueDeadTasks() {
  return http.post<number>('/admin/tasks/dead/requeue')
}
