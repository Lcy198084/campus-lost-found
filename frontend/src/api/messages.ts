import { http } from './http'
import type { ConversationView, MessagePage, MessageView } from './types'

export function openConversation(targetUserId: number) {
  return http.post<ConversationView>('/conversations', { targetUserId })
}

export function listConversations() {
  return http.get<ConversationView[]>('/conversations')
}

export function fetchChatUnread() {
  return http.get<{ count: number }>('/conversations/unread-count', undefined, { silent: true })
}

export function listMessages(conversationId: number, params?: { afterId?: number; beforeId?: number }) {
  return http.get<MessagePage>(`/conversations/${conversationId}/messages`, params, { silent: true })
}

export function sendMessage(conversationId: number, content: string) {
  return http.post<MessageView>(`/conversations/${conversationId}/messages`, { content })
}

export function markConversationRead(conversationId: number) {
  return http.patch<void>(`/conversations/${conversationId}/read`, undefined, { silent: true })
}
