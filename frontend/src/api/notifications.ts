import { http } from './http'
import type { NotificationView, PageQuery, PageResult } from './types'

export function listNotifications(params: PageQuery) {
  return http.get<PageResult<NotificationView>>('/notifications', params)
}

export function fetchUnreadCount() {
  return http.get<number>('/notifications/unread-count', undefined, { silent: true })
}

export function markNotificationRead(id: number) {
  return http.patch<void>(`/notifications/${id}/read`)
}

export function markAllNotificationsRead() {
  return http.patch<number>('/notifications/read-all')
}
