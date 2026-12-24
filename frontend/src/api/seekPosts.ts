import { http } from './http'
import type {
  MatchView,
  PageQuery,
  PageResult,
  SeekPostPayload,
  SeekPostQuery,
  SeekPostView,
} from './types'

export function listSeekPosts(params: SeekPostQuery) {
  return http.get<PageResult<SeekPostView>>('/seek-posts', params)
}

export function listMySeekPosts(params: PageQuery) {
  return http.get<PageResult<SeekPostView>>('/seek-posts/mine', params)
}

export function getSeekPost(id: number) {
  return http.get<SeekPostView>(`/seek-posts/${id}`)
}

export function createSeekPost(payload: SeekPostPayload) {
  return http.post<SeekPostView>('/seek-posts', payload)
}

export function updateSeekPost(id: number, payload: SeekPostPayload) {
  return http.put<SeekPostView>(`/seek-posts/${id}`, payload)
}

export function getSeekMatches(id: number) {
  return http.get<MatchView[]>(`/seek-posts/${id}/matches`)
}

export function submitMatchFeedback(seekPostId: number, matchId: number, feedback: 'USEFUL' | 'NOT_USEFUL') {
  return http.post<MatchView>(`/seek-posts/${seekPostId}/matches/${matchId}/feedback`, { feedback })
}

export function rematchSeekPost(id: number) {
  return http.post<void>(`/seek-posts/${id}/rematch`)
}

export function changeSeekPostStatus(id: number, status: string) {
  return http.patch<SeekPostView>(`/seek-posts/${id}/status`, { status })
}

export function deleteSeekPost(id: number) {
  return http.delete<void>(`/seek-posts/${id}`)
}
