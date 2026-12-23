import { http } from './http'

export function uploadImage(file: File) {
  const form = new FormData()
  form.append('file', file)
  return http.post<{ url: string }>('/files/upload', form)
}
