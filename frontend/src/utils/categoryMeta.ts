import type { Component } from 'vue'
import { Handbag, Iphone, Key, MoreFilled, Mug, Postcard, Reading, Umbrella } from '@element-plus/icons-vue'

export interface CategoryMeta {
  icon: Component
  color: string
  from: string
  to: string
}

const META: Record<string, CategoryMeta> = {
  证件卡片: { icon: Postcard, color: '#1d4ed8', from: '#e6eeff', to: '#d7e4ff' },
  电子设备: { icon: Iphone, color: '#0369a1', from: '#e0f2fe', to: '#cdeafe' },
  钥匙: { icon: Key, color: '#b45309', from: '#fff4dc', to: '#ffeac2' },
  水杯餐具: { icon: Mug, color: '#0f766e', from: '#dcf5f0', to: '#c9eee7' },
  雨伞: { icon: Umbrella, color: '#6d28d9', from: '#efe9ff', to: '#e2d8ff' },
  书籍文具: { icon: Reading, color: '#be185d', from: '#ffe6ef', to: '#ffd6e4' },
  衣物包袋: { icon: Handbag, color: '#c2410c', from: '#ffedd9', to: '#ffdfc2' },
  其他: { icon: MoreFilled, color: '#475467', from: '#eef0f4', to: '#e2e6ec' },
}

const DEFAULT_META: CategoryMeta = META['其他']

export function categoryMeta(name?: string | null): CategoryMeta {
  if (!name) {
    return DEFAULT_META
  }
  return META[name] ?? DEFAULT_META
}

const STATUS_DOT: Record<string, string> = {
  primary: '#2563eb',
  success: '#16a34a',
  warning: '#d97706',
  info: '#64748b',
  danger: '#dc2626',
}

export function statusDot(type: string): string {
  return STATUS_DOT[type] ?? '#64748b'
}
