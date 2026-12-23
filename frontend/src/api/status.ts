import { http } from './http'

export function fetchStatus() {
  return http.get<Record<string, unknown>>('/status', undefined, { silent: true })
}
