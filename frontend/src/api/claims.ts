import { http } from './http'
import type { ClaimPayload, ClaimView, PageQuery, PageResult } from './types'

export function createClaim(payload: ClaimPayload) {
  return http.post<ClaimView>('/claims', payload)
}

export function listMyClaims(params: PageQuery) {
  return http.get<PageResult<ClaimView>>('/claims/mine', params)
}

export function listReceivedClaims(params: PageQuery) {
  return http.get<PageResult<ClaimView>>('/claims/received', params)
}

export function handleClaim(id: number, status: string) {
  return http.patch<ClaimView>(`/claims/${id}/status`, { status })
}
