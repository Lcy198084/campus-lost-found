<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { listNotifications, markAllNotificationsRead, markNotificationRead } from '../api/notifications'
import type { NotificationView } from '../api/types'
import EmptyState from '../components/EmptyState.vue'
import { useNotificationStore } from '../stores/notification'
import { formatDateTime, notificationTypeLabel } from '../utils/format'

const router = useRouter()
const notificationStore = useNotificationStore()

const list = ref<NotificationView[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = 8
const loading = ref(false)
const markingAll = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await listNotifications({ page: page.value, size: pageSize })
    list.value = res.list
    total.value = res.total
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    loading.value = false
  }
}

async function open(item: NotificationView) {
  if (!item.isRead) {
    try {
      await markNotificationRead(item.id)
      item.isRead = true
      notificationStore.refreshUnread()
    } catch {
      // 错误提示由请求拦截器统一处理
    }
  }
  if (item.type === 'MATCH' && item.relatedId) {
    router.push(`/lost-items/${item.relatedId}`)
  } else if (item.type === 'CLAIM') {
    const tab = item.title.includes('收到') ? 'received' : 'claims'
    router.push({ path: '/me', query: { tab } })
  }
}

async function readAll() {
  markingAll.value = true
  try {
    await markAllNotificationsRead()
    ElMessage.success('已全部标记为已读')
    await load()
    notificationStore.refreshUnread()
  } catch {
    // 错误提示由请求拦截器统一处理
  } finally {
    markingAll.value = false
  }
}

function changePage(next: number) {
  page.value = next
  load()
}

onMounted(() => {
  load()
  notificationStore.refreshUnread()
})
</script>

<template>
  <div class="page-container fade-up narrow">
    <div class="page-heading">
      <div>
        <span class="kicker mono">[ 站内信 · INBOX ]</span>
        <h2>消息通知</h2>
        <p>未读 {{ notificationStore.unread }} 条，匹配线索和认领进度都会在这里提醒你</p>
      </div>
      <el-button :disabled="notificationStore.unread === 0" :loading="markingAll" @click="readAll">
        <el-icon class="mr-1"><Check /></el-icon>全部已读
      </el-button>
    </div>

    <div v-loading="loading" class="panel notif-panel">
      <div v-if="list.length > 0" class="notif-list">
        <button
          v-for="item in list"
          :key="item.id"
          type="button"
          class="notif-row"
          :class="{ unread: !item.isRead }"
          @click="open(item)"
        >
          <span class="dot" :class="{ hidden: item.isRead }"></span>
          <span class="type-chip mono" :class="item.type.toLowerCase()">{{ notificationTypeLabel(item.type) }}</span>
          <div class="notif-main">
            <div class="notif-top">
              <span class="notif-title">{{ item.title }}</span>
              <span class="notif-time mono">{{ formatDateTime(item.createdAt) }}</span>
            </div>
            <p class="notif-content">{{ item.content }}</p>
          </div>
          <el-icon class="arrow"><ArrowRight /></el-icon>
        </button>
      </div>
      <EmptyState
        v-else-if="!loading"
        text="信箱里静悄悄的"
        sub="没有新消息，小守都打瞌睡了。有匹配线索和认领进度会第一时间通知你"
        pose="sleep"
        :size="128"
      />
      <div v-if="total > pageSize" class="pagination-wrap">
        <el-pagination
          background
          layout="prev, pager, next"
          :total="total"
          :page-size="pageSize"
          :current-page="page"
          @current-change="changePage"
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.narrow {
  max-width: 900px;
}

.mr-1 {
  margin-right: 4px;
}

.kicker {
  display: block;
  font-size: 11.5px;
  font-weight: 700;
  letter-spacing: 0.1em;
  color: var(--lf-amber);
  margin-bottom: 8px;
}

.notif-panel {
  padding: 10px 12px 20px;
}

.notif-list {
  display: flex;
  flex-direction: column;
}

.notif-row {
  position: relative;
  display: flex;
  align-items: flex-start;
  gap: 12px;
  width: 100%;
  padding: 16px 14px;
  border: none;
  border-bottom: 1px dashed var(--lf-border);
  background: transparent;
  text-align: left;
  cursor: pointer;
  font-family: inherit;
  border-radius: 12px;
  transition: background 0.2s;
}

.notif-row:last-child {
  border-bottom: none;
}

.notif-row:hover {
  background: rgba(255, 255, 255, 0.03);
}

.notif-row.unread {
  background: rgba(255, 180, 84, 0.06);
}

.notif-row.unread:hover {
  background: rgba(255, 180, 84, 0.1);
}

.dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--lf-amber);
  box-shadow: 0 0 10px rgba(255, 180, 84, 0.9);
  margin-top: 9px;
  flex-shrink: 0;
}

.dot.hidden {
  background: transparent;
  box-shadow: none;
}

.type-chip {
  flex-shrink: 0;
  font-size: 11px;
  font-weight: 700;
  padding: 2px 9px;
  border-radius: 6px;
  border: 1px solid;
  margin-top: 2px;
  white-space: nowrap;
}

.type-chip.match {
  color: var(--lf-amber-strong);
  background: var(--lf-amber-soft);
  border-color: rgba(255, 180, 84, 0.42);
}

.type-chip.claim {
  color: var(--lf-cyan);
  background: var(--lf-cyan-soft);
  border-color: rgba(110, 231, 242, 0.36);
}

.type-chip.system {
  color: #9aa7c0;
  background: rgba(46, 60, 94, 0.35);
  border-color: #2e3c5e;
}

.notif-main {
  flex: 1;
  min-width: 0;
}

.notif-top {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  align-items: center;
  margin-bottom: 3px;
}

.notif-title {
  font-weight: 700;
  font-size: 14.5px;
  color: var(--lf-text);
}

.notif-time {
  font-size: 11px;
  color: var(--lf-text-muted);
  white-space: nowrap;
  flex-shrink: 0;
}

.notif-content {
  font-size: 13.5px;
  color: var(--lf-text-secondary);
  line-height: 1.65;
  word-break: break-word;
}

.arrow {
  color: #3c4c70;
  margin-top: 4px;
  flex-shrink: 0;
}

@media (max-width: 640px) {
  .notif-top {
    flex-direction: column;
    align-items: flex-start;
    gap: 2px;
  }

  .type-chip {
    display: none;
  }
}
</style>
