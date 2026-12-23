import { http } from './http'
import type { SearchResult } from './types'

export interface SemanticSearchParams {
  query: string
  categoryId?: number | null
  status?: string
  size?: number
}

export function searchSemantic<T>(type: 'lost' | 'seek', params: SemanticSearchParams) {
  return http.get<SearchResult<T>>('/search', { type, ...params })
}
