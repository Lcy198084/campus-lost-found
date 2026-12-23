import axios, { type AxiosRequestConfig } from 'axios'
import { ElMessage } from 'element-plus'
import type { Result } from './types'

export const TOKEN_KEY = 'lf_token'
export const USER_KEY = 'lf_user'

interface RequestOptions {
  silent?: boolean
}

interface ErrorBody {
  code?: number
  message?: string
}

const instance = axios.create({
  baseURL: '/api',
  timeout: 20000,
})

instance.interceptors.request.use((config) => {
  const token = localStorage.getItem(TOKEN_KEY)
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
})

export class ApiError extends Error {
  status: number

  constructor(message: string, status: number) {
    super(message)
    this.status = status
  }
}

async function request<T>(config: AxiosRequestConfig, options: RequestOptions = {}): Promise<T> {
  try {
    const response = await instance.request<Result<T>>(config)
    const result = response.data
    if (result && typeof result.code === 'number' && result.code !== 0) {
      throw new ApiError(result.message || '请求失败', response.status)
    }
    return result.data
  } catch (error) {
    let message = '网络异常，请稍后重试'
    let status = 0
    if (error instanceof ApiError) {
      message = error.message
      status = error.status
    } else if (axios.isAxiosError(error)) {
      status = error.response?.status ?? 0
      const body = error.response?.data as ErrorBody | undefined
      if (body?.message) {
        message = body.message
      } else if (error.code === 'ECONNABORTED') {
        message = '请求超时，请稍后重试'
      } else if (!error.response) {
        message = '无法连接服务器，请确认后端服务已启动'
      } else {
        message = '请求失败，请稍后重试'
      }
    }
    if (status === 401) {
      localStorage.removeItem(TOKEN_KEY)
      localStorage.removeItem(USER_KEY)
      window.dispatchEvent(new Event('lf-unauthorized'))
    }
    if (!options.silent) {
      ElMessage.error(message)
    }
    throw new ApiError(message, status)
  }
}

export const http = {
  get<T>(url: string, params?: object, options?: RequestOptions) {
    return request<T>({ method: 'GET', url, params }, options)
  },
  post<T>(url: string, data?: unknown, options?: RequestOptions) {
    return request<T>({ method: 'POST', url, data }, options)
  },
  put<T>(url: string, data?: unknown, options?: RequestOptions) {
    return request<T>({ method: 'PUT', url, data }, options)
  },
  patch<T>(url: string, data?: unknown, options?: RequestOptions) {
    return request<T>({ method: 'PATCH', url, data }, options)
  },
  delete<T>(url: string, options?: RequestOptions) {
    return request<T>({ method: 'DELETE', url }, options)
  },
}
