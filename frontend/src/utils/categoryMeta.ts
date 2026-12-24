import type { Component } from 'vue'
import { Handbag, Iphone, Key, MoreFilled, Mug, Postcard, Reading, Umbrella } from '@element-plus/icons-vue'

export interface CategoryMeta {
  icon: Component
  color: string
  from: string
  to: string
}

/** 夜间版的类别封面色：深色底 + 霓虹感的类别色 */
const META: Record<string, CategoryMeta> = {
  证件卡片: { icon: Postcard, color: '#ffb066', from: '#3f221a', to: '#2b1712' },
  电子设备: { icon: Iphone, color: '#b49cff', from: '#3f221a', to: '#19153c' },
  钥匙: { icon: Key, color: '#ffd166', from: '#4a3a14', to: '#30260d' },
  水杯餐具: { icon: Mug, color: '#5ce1c4', from: '#113c35', to: '#0c2a25' },
  雨伞: { icon: Umbrella, color: '#ff8fc0', from: '#48203b', to: '#31152a' },
  书籍文具: { icon: Reading, color: '#ffa26b', from: '#4a2a16', to: '#301d0f' },
  衣物包袋: { icon: Handbag, color: '#ffb066', from: '#3a221c', to: '#0e2438' },
  其他: { icon: MoreFilled, color: '#d2b8aa', from: '#27304a', to: '#1a2236' },
}

const DEFAULT_META: CategoryMeta = META['其他']

export function categoryMeta(name?: string | null): CategoryMeta {
  if (!name) {
    return DEFAULT_META
  }
  return META[name] ?? DEFAULT_META
}

const STATUS_DOT: Record<string, string> = {
  primary: '#ff8a3d',
  success: '#4ade80',
  warning: '#ff8a3d',
  info: '#a98c7d',
  danger: '#ff5d6c',
}

export function statusDot(type: string): string {
  return STATUS_DOT[type] ?? '#a98c7d'
}
