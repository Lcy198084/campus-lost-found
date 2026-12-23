export type TagType = 'primary' | 'success' | 'info' | 'warning' | 'danger'

export interface StatusMeta {
  label: string
  type: TagType
}

const LOST_STATUS: Record<string, StatusMeta> = {
  OPEN: { label: '待认领', type: 'success' },
  CLAIMING: { label: '认领中', type: 'warning' },
  CLAIMED: { label: '已认领', type: 'info' },
  CLOSED: { label: '已下架', type: 'info' },
}

const SEEK_STATUS: Record<string, StatusMeta> = {
  SEARCHING: { label: '寻找中', type: 'primary' },
  FOUND: { label: '已找回', type: 'success' },
  CLOSED: { label: '已关闭', type: 'info' },
}

const CLAIM_STATUS: Record<string, StatusMeta> = {
  PENDING: { label: '待审核', type: 'warning' },
  APPROVED: { label: '已通过', type: 'success' },
  REJECTED: { label: '已拒绝', type: 'danger' },
}

const SOURCE_LABEL: Record<string, string> = {
  semantic: '语义召回',
  keyword: '关键词召回',
  hybrid: '混合召回',
}

const NOTIFICATION_TYPE: Record<string, string> = {
  MATCH: '匹配通知',
  CLAIM: '认领通知',
  SYSTEM: '系统通知',
}

const FALLBACK: StatusMeta = { label: '未知', type: 'info' }

export function lostStatus(status: string | null | undefined): StatusMeta {
  return (status && LOST_STATUS[status]) || FALLBACK
}

export function seekStatus(status: string | null | undefined): StatusMeta {
  return (status && SEEK_STATUS[status]) || FALLBACK
}

export function claimStatus(status: string | null | undefined): StatusMeta {
  return (status && CLAIM_STATUS[status]) || FALLBACK
}

export function sourceLabel(source: string | null | undefined): string {
  return (source && SOURCE_LABEL[source]) || '召回'
}

export function notificationTypeLabel(type: string | null | undefined): string {
  return (type && NOTIFICATION_TYPE[type]) || '通知'
}

export const LOST_STATUS_OPTIONS = Object.entries(LOST_STATUS).map(([value, meta]) => ({
  value,
  label: meta.label,
}))

export const SEEK_STATUS_OPTIONS = Object.entries(SEEK_STATUS).map(([value, meta]) => ({
  value,
  label: meta.label,
}))

export function formatDateTime(value: string | null | undefined): string {
  if (!value) {
    return '未填写'
  }
  const text = value.replace('T', ' ')
  return text.length >= 16 ? text.slice(0, 16) : text
}

/** 把后端时间转成日期选择器使用的 yyyy-MM-ddTHH:mm:ss 格式 */
export function toDateTimeInput(value: string | null | undefined): string {
  if (!value) {
    return ''
  }
  return value.replace(' ', 'T').slice(0, 19)
}
