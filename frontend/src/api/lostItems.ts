import { http } from './http'
import type {
  LostItemPayload,
  LostItemQuery,
  LostItemView,
  PageQuery,
  PageResult,
} from './types'

export function listLostItems(params: LostItemQuery) {
  return http.get<PageResult<LostItemView>>('/lost-items', params)
}

export function listMyLostItems(params: PageQuery) {
  return http.get<PageResult<LostItemView>>('/lost-items/mine', params)
}

export function getLostItem(id: number) {
  return http.get<LostItemView>(`/lost-items/${id}`)
}

export function createLostItem(payload: LostItemPayload) {
  return http.post<LostItemView>('/lost-items', payload)
}

export function updateLostItem(id: number, payload: LostItemPayload) {
  return http.put<LostItemView>(`/lost-items/${id}`, payload)
}

export function changeLostItemStatus(id: number, status: string) {
  return http.patch<LostItemView>(`/lost-items/${id}/status`, { status })
}

export function deleteLostItem(id: number) {
  return http.delete<void>(`/lost-items/${id}`)
}
