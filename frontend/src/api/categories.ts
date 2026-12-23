import { http } from './http'
import type { CategoryView } from './types'

export function listCategories() {
  return http.get<CategoryView[]>('/categories')
}
