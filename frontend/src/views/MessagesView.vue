<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import {
  listConversations,
  listMessages,
  markConversationRead,
  sendMessage,
} from '../api/messages'
import type { ConversationView, MessageView } from '../api/types'
import EmptyState from '../components/EmptyState.vue'
import { useAuthStore } from '../stores/auth'
import { useChatStore } from '../stores/chat'

const MAX_CHARS = 2000
const EMOJIS = ['😀', '😂', '🥺', '👍', '🙏', '❤️', '🎉', '📍', '⏰', '📱', '☔', '🎒']

const route = useRoute()
const router = useRouter()
const auth = useAuthStore()
const chat = useChatStore()

const conversations = ref<ConversationView[]>([])
const conversationsLoading = ref(true)
const activeId = ref<number | null>(null)
const messages = ref<MessageView[]>([])
const messagesLoading = ref(false)
const hasMore = ref(false)
const sending = ref(false)
const draft = ref('')
const drafts = ref<Record<number, string>>({})
const showEmoji = ref(false)
const isMobile = ref(window.innerWidth <= 768)
const mobileChat = ref(false)
const scrollRef = ref<HTMLElement>()
let pollTimer: number | undefined

const myId = computed(() => auth.user?.id ?? 0)
const activeConversation = computed(() => conversations.value.find((c) => c.id === activeId.value) || null)
const charCount = computed(() => Array.from(draft.value).length)
const overLimit = computed(() => charCount.value > MAX_CHARS)
const nearLimit = computed(() => charCount.value >= MAX_CHARS - 200)
const canSend = computed(() => draft.value.trim().length > 0 && !overLimit.value && !sending.value)
const lastOwnMessageId = computed(() => {
  for (let i = messages.value.length - 1; i >= 0; i -= 1) {
    if (messages.value[i].senderId === myId.value) {
      return messages.value[i].id
    }
  }
  return 0
})

function parseDate(value: string) {
  return new Date(value.replace(' ', 'T'))
}

function pad(n: number) {
  return String(n).padStart(2, '0')
}

function shortTime(value: string | null) {
  if (!value) {
    return ''
  }
  const d = parseDate(value)
  const now = new Date()
  const sameDay =
    d.getFullYear() === now.getFullYear() && d.getMonth() === now.getMonth() && d.getDate() === now.getDate()
  const hm = `${pad(d.getHours())}:${pad(d.getMinutes())}`
  if (sameDay) {
    return hm
  }
  return `${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${hm}`
}

function timeDivider(index: number) {
  const current = messages.value[index]
  if (index === 0) {
    return timeLabel(current.createdAt)
  }
  const prev = messages.value[index - 1]
  if (parseDate(current.createdAt).getTime() - parseDate(prev.createdAt).getTime() > 5 * 60 * 1000) {
    return timeLabel(current.createdAt)
  }
  return ''
}

function timeLabel(value: string) {
  const d = parseDate(value)
  const now = new Date()
  const hm = `${pad(d.getHours())}:${pad(d.getMinutes())}`
  const today = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime()
  const day = new Date(d.getFullYear(), d.getMonth(), d.getDate()).getTime()
  const diffDays = Math.round((today - day) / 86400000)
  if (diffDays === 0) {
    return hm
  }
  if (diffDays === 1) {
    return `昨天 ${hm}`
  }
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())} ${hm}`
}

function avatarText(name: string | null | undefined) {
  return (name || '用').slice(0, 1)
}

function isNearBottom() {
  const el = scrollRef.value
  if (!el) {
    return true
  }
  return el.scrollHeight - el.scrollTop - el.clientHeight < 120
}

async function scrollToBottom() {
  await nextTick()
  const el = scrollRef.value
  if (el) {
    el.scrollTop = el.scrollHeight
  }
}

function saveCurrentDraft() {
  if (activeId.value) {
    drafts.value[activeId.value] = draft.value
  }
}

async function loadConversations() {
  conversationsLoading.value = true
  try {
    conversations.value = await listConversations()
  } catch {
    conversations.value = []
  } finally {
    conversationsLoading.value = false
  }
}

async function fetchMessages(options: { forceScroll?: boolean } = {}) {
  const id = activeId.value
  if (!id) {
    return
  }
  const nearBottom = isNearBottom()
  const previousLastId = messages.value.length ? messages.value[messages.value.length - 1].id : 0
  try {
    const res = await listMessages(id)
    if (id !== activeId.value) {
      return
    }
    messages.value = res.list
    hasMore.value = res.hasMore
    const hasUnread = res.list.some((m) => m.senderId !== myId.value && !m.isRead)
    if (hasUnread) {
      markConversationRead(id)
        .then(() => {
          messages.value = messages.value.map((m) =>
            m.senderId !== myId.value ? { ...m, isRead: true } : m,
          )
          const item = conversations.value.find((c) => c.id === id)
          if (item) {
            item.unreadCount = 0
          }
          chat.refreshUnread()
        })
        .catch(() => undefined)
    }
    const lastId = res.list.length ? res.list[res.list.length - 1].id : 0
    if (options.forceScroll || (lastId !== previousLastId && nearBottom)) {
      await scrollToBottom()
    }
  } catch {
    // 保留已有消息，轮询失败时等待下次重试
  }
}

async function selectConversation(id: number, options: { fromRoute?: boolean } = {}) {
  if (activeId.value && activeId.value !== id) {
    saveCurrentDraft()
  }
  activeId.value = id
  draft.value = drafts.value[id] ?? ''
  showEmoji.value = false
  mobileChat.value = true
  messages.value = []
  messagesLoading.value = true
  hasMore.value = false
  if (!options.fromRoute) {
    router.replace(`/messages/${id}`)
  }
  try {
    await fetchMessages({ forceScroll: true })
  } finally {
    messagesLoading.value = false
  }
  startPolling()
}

function startPolling() {
  stopPolling()
  pollTimer = window.setInterval(() => {
    fetchMessages()
  }, 3000)
}

function stopPolling() {
  if (pollTimer !== undefined) {
    window.clearInterval(pollTimer)
    pollTimer = undefined
  }
}

async function loadOlder() {
  const id = activeId.value
  if (!id || !messages.value.length || !hasMore.value) {
    return
  }
  const el = scrollRef.value
  const oldHeight = el?.scrollHeight ?? 0
  const oldTop = el?.scrollTop ?? 0
  try {
    const res = await listMessages(id, { beforeId: messages.value[0].id })
    messages.value = [...res.list, ...messages.value]
    hasMore.value = res.hasMore
    await nextTick()
    if (el) {
      el.scrollTop = oldTop + (el.scrollHeight - oldHeight)
    }
  } catch {
    // 忽略本次加载失败
  }
}

async function send() {
  if (!canSend.value || !activeId.value) {
    return
  }
  const id = activeId.value
  const content = draft.value.trim()
  sending.value = true
  try {
    const saved = await sendMessage(id, content)
    if (activeId.value === id) {
      messages.value = [...messages.value.filter((m) => m.id !== saved.id), saved]
      draft.value = ''
      drafts.value[id] = ''
      showEmoji.value = false
      await scrollToBottom()
      const conv = conversations.value.find((c) => c.id === id)
      if (conv) {
        conv.lastMessage = saved.content
        conv.lastMessageAt = saved.createdAt
      }
    } else {
      drafts.value[id] = content
      draft.value = ''
    }
  } catch {
    // 发送失败保留输入内容，错误提示由请求拦截器统一展示
  } finally {
    sending.value = false
  }
}

function onKeydown(event: Event | KeyboardEvent) {
  const e = event as KeyboardEvent
  if (e.key === 'Enter' && !e.shiftKey) {
    if (e.isComposing) {
      return
    }
    e.preventDefault()
    send()
  }
}

function addEmoji(emoji: string) {
  if (overLimit.value) {
    return
  }
  draft.value += emoji
  showEmoji.value = false
}

function backToList() {
  saveCurrentDraft()
  mobileChat.value = false
  stopPolling()
  router.replace('/messages')
}

function onResize() {
  isMobile.value = window.innerWidth <= 768
}

onMounted(async () => {
  window.addEventListener('resize', onResize)
  await loadConversations()
  const routeId = Number(route.params.conversationId)
  if (routeId) {
    await selectConversation(routeId, { fromRoute: true })
  } else if (!isMobile.value && conversations.value.length > 0) {
    await selectConversation(conversations.value[0].id, { fromRoute: true })
  }
})

onUnmounted(() => {
  window.removeEventListener('resize', onResize)
  stopPolling()
})
</script>

<template>
  <div class="page-container messages-page fade-up">
    <div class="page-heading messages-heading">
      <div>
        <span class="kicker mono">[ 站内私聊 · MESSAGES ]</span>
        <h2>私聊</h2>
        <p>在失物或寻物详情里可以直接私信对方，约定核验和领取方式</p>
      </div>
    </div>

    <div class="chat-shell panel">
      <!-- 会话列表 -->
      <aside class="conv-pane" :class="{ 'mobile-hidden': isMobile && mobileChat }">
        <div class="conv-head">
          <span class="mono">会话</span>
          <small class="mono">{{ conversations.length }}</small>
        </div>
        <div v-if="conversationsLoading" class="conv-loading">
          <el-skeleton :rows="5" animated />
        </div>
        <div v-else-if="conversations.length === 0" class="conv-empty">
          <EmptyState
            text="还没有私聊"
            sub="到失物或寻物详情页点私信发布者就能开始"
            pose="sleep"
            :size="104"
          />
        </div>
        <div v-else class="conv-list">
          <button
            v-for="conv in conversations"
            :key="conv.id"
            type="button"
            class="conv-item"
            :class="{ active: conv.id === activeId }"
            @click="selectConversation(conv.id)"
          >
            <span class="conv-avatar">{{ avatarText(conv.targetName) }}</span>
            <span class="conv-main">
              <span class="conv-top">
                <strong class="ellipsis-1">{{ conv.targetName }}</strong>
                <small class="mono">{{ shortTime(conv.lastMessageAt || conv.updatedAt) }}</small>
              </span>
              <span class="conv-bottom">
                <span class="conv-preview ellipsis-1">{{ conv.lastMessage || '还没有消息' }}</span>
                <span v-if="conv.unreadCount > 0" class="conv-unread mono">{{ conv.unreadCount > 99 ? '99+' : conv.unreadCount }}</span>
              </span>
            </span>
          </button>
        </div>
      </aside>

      <!-- 聊天窗口 -->
      <section class="chat-pane" :class="{ 'mobile-hidden': isMobile && !mobileChat }">
        <template v-if="activeConversation">
          <header class="chat-head">
            <button v-if="isMobile" type="button" class="back-btn" @click="backToList">
              <el-icon><ArrowLeft /></el-icon>
            </button>
            <span class="conv-avatar small">{{ avatarText(activeConversation.targetName) }}</span>
            <div class="chat-peer">
              <strong>{{ activeConversation.targetName }}</strong>
              <small class="mono">站内私聊 · 每 3 秒自动刷新</small>
            </div>
          </header>

          <div ref="scrollRef" class="chat-messages">
            <button v-if="hasMore" type="button" class="older-btn mono" @click="loadOlder">
              加载更早的消息
            </button>
            <div v-if="messagesLoading" class="chat-loading">
              <el-skeleton :rows="5" animated />
            </div>
            <div v-else-if="messages.length === 0" class="chat-blank">
              <p>还没有聊过，发一条消息打招呼吧</p>
            </div>
            <template v-else>
              <template v-for="(msg, index) in messages" :key="msg.id">
                <div v-if="timeDivider(index)" class="time-divider mono">
                  <span>{{ timeDivider(index) }}</span>
                </div>
                <div class="msg-row" :class="{ own: msg.senderId === myId }">
                  <span v-if="msg.senderId !== myId" class="msg-avatar">{{ avatarText(activeConversation.targetName) }}</span>
                  <div class="msg-body">
                    <div class="bubble">{{ msg.content }}</div>
                    <div v-if="msg.senderId === myId && msg.id === lastOwnMessageId" class="read-state mono">
                      {{ msg.isRead ? '已读' : '未读' }}
                    </div>
                  </div>
                  <span v-if="msg.senderId === myId" class="msg-avatar own">{{ auth.avatarText }}</span>
                </div>
              </template>
            </template>
          </div>

          <footer class="chat-composer">
            <div v-if="showEmoji" class="emoji-panel">
              <button v-for="emoji in EMOJIS" :key="emoji" type="button" @click="addEmoji(emoji)">{{ emoji }}</button>
            </div>
            <el-input
              v-model="draft"
              type="textarea"
              :autosize="{ minRows: 1, maxRows: 5 }"
              resize="none"
              placeholder="输入消息，Enter 发送，Shift + Enter 换行"
              @keydown="onKeydown"
            />
            <div class="composer-bar">
              <div class="composer-left">
                <button type="button" class="emoji-btn" :class="{ active: showEmoji }" @click="showEmoji = !showEmoji">
                  <el-icon><Star /></el-icon>
                </button>
                <span
                  class="char-count mono"
                  :class="{ danger: overLimit, warn: nearLimit && !overLimit }"
                >
                  {{ overLimit ? `已超出 ${charCount - MAX_CHARS} 字，请删减后发送` : `${charCount}/${MAX_CHARS}` }}
                </span>
              </div>
              <el-button type="primary" :disabled="!canSend" :loading="sending" @click="send">发送</el-button>
            </div>
          </footer>
        </template>
        <div v-else class="chat-placeholder">
          <EmptyState
            text="选择一段会话开始私聊"
            sub="也可以从失物或寻物详情页直接发起"
            pose="sleep"
            :size="124"
          />
        </div>
      </section>
    </div>
  </div>
</template>

<style scoped>
.messages-page {
  padding-bottom: 40px;
}

.messages-heading {
  margin-bottom: 16px;
}

.kicker {
  display: block;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.1em;
  color: var(--lf-amber);
  margin-bottom: 8px;
}

.chat-shell {
  display: grid;
  grid-template-columns: 300px 1fr;
  min-height: 560px;
  max-height: calc(100vh - 260px);
  overflow: hidden;
  padding: 0;
}

.conv-pane {
  border-right: 1px solid var(--lf-border);
  display: flex;
  flex-direction: column;
  min-height: 0;
}

.conv-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 16px;
  border-bottom: 1px solid var(--lf-border);
  font-size: 13px;
  color: var(--lf-text-secondary);
  font-weight: 600;
}

.conv-head small {
  color: var(--lf-text-muted);
}

.conv-loading,
.conv-empty {
  padding: 18px 14px;
}

.conv-list {
  flex: 1;
  overflow-y: auto;
}

.conv-item {
  display: flex;
  gap: 10px;
  width: 100%;
  padding: 12px 14px;
  border: none;
  border-bottom: 1px solid rgba(255, 255, 255, 0.04);
  background: transparent;
  text-align: left;
  cursor: pointer;
  color: inherit;
  transition: background 0.15s ease;
}

.conv-item:hover {
  background: rgba(255, 180, 84, 0.05);
}

.conv-item.active {
  background: rgba(255, 180, 84, 0.1);
}

.conv-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background: rgba(255, 180, 84, 0.16);
  color: var(--lf-amber-strong);
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.conv-avatar.small {
  width: 32px;
  height: 32px;
  font-size: 13px;
}

.conv-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.conv-top,
.conv-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  min-width: 0;
}

.conv-top strong {
  font-size: 14px;
  color: var(--lf-text);
}

.conv-top small {
  font-size: 11px;
  color: var(--lf-text-muted);
  flex-shrink: 0;
}

.conv-preview {
  font-size: 12.5px;
  color: var(--lf-text-muted);
}

.conv-unread {
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 999px;
  background: var(--lf-red);
  color: #fff;
  font-size: 11px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.chat-pane {
  display: flex;
  flex-direction: column;
  min-width: 0;
  min-height: 0;
}

.chat-head {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 12px 18px;
  border-bottom: 1px solid var(--lf-border);
}

.chat-peer {
  display: flex;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.chat-peer strong {
  font-size: 15px;
  color: var(--lf-text);
}

.chat-peer small {
  font-size: 11px;
  color: var(--lf-text-muted);
}

.back-btn {
  border: none;
  background: transparent;
  color: var(--lf-text-secondary);
  cursor: pointer;
  padding: 4px;
  display: inline-flex;
}

.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px 18px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  min-height: 0;
}

.older-btn {
  align-self: center;
  border: 1px solid var(--lf-border);
  background: transparent;
  color: var(--lf-text-muted);
  font-size: 12px;
  padding: 4px 12px;
  border-radius: 999px;
  cursor: pointer;
}

.time-divider {
  display: flex;
  justify-content: center;
  margin: 4px 0;
}

.time-divider span {
  font-size: 11px;
  color: var(--lf-text-muted);
  background: rgba(255, 255, 255, 0.04);
  padding: 2px 10px;
  border-radius: 999px;
}

.msg-row {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  max-width: 86%;
}

.msg-row.own {
  align-self: flex-end;
  flex-direction: row;
  justify-content: flex-end;
}

.msg-avatar {
  width: 30px;
  height: 30px;
  border-radius: 50%;
  background: rgba(120, 145, 200, 0.2);
  color: #c6d4f5;
  font-size: 12px;
  font-weight: 700;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.msg-avatar.own {
  background: rgba(255, 180, 84, 0.2);
  color: var(--lf-amber-strong);
}

.msg-body {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
}

.msg-row.own .msg-body {
  align-items: flex-end;
}

.bubble {
  padding: 9px 13px;
  border-radius: 12px 12px 12px 4px;
  background: #18233d;
  border: 1px solid rgba(255, 255, 255, 0.06);
  color: var(--lf-text);
  font-size: 14px;
  line-height: 1.65;
  white-space: pre-wrap;
  word-break: break-word;
  max-width: 100%;
}

.msg-row.own .bubble {
  border-radius: 12px 12px 4px 12px;
  background: linear-gradient(135deg, rgba(255, 180, 84, 0.95), rgba(255, 150, 62, 0.95));
  color: #1a1206;
  border-color: transparent;
}

.read-state {
  font-size: 11px;
  color: var(--lf-text-muted);
}

.chat-blank,
.chat-placeholder {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  color: var(--lf-text-muted);
  font-size: 13px;
  padding: 30px;
}

.chat-composer {
  border-top: 1px solid var(--lf-border);
  padding: 12px 16px 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.emoji-panel {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  padding: 8px;
  border-radius: 10px;
  background: #0e1628;
  border: 1px solid var(--lf-border);
}

.emoji-panel button {
  width: 32px;
  height: 32px;
  border: none;
  border-radius: 8px;
  background: transparent;
  font-size: 18px;
  cursor: pointer;
}

.emoji-panel button:hover {
  background: rgba(255, 255, 255, 0.06);
}

.composer-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
}

.composer-left {
  display: flex;
  align-items: center;
  gap: 10px;
  min-width: 0;
}

.emoji-btn {
  border: 1px solid var(--lf-border);
  background: transparent;
  color: var(--lf-text-secondary);
  border-radius: 8px;
  width: 30px;
  height: 30px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
}

.emoji-btn.active,
.emoji-btn:hover {
  border-color: rgba(255, 180, 84, 0.5);
  color: var(--lf-amber);
}

.char-count {
  font-size: 11.5px;
  color: var(--lf-text-muted);
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.char-count.warn {
  color: var(--lf-amber-strong);
}

.char-count.danger {
  color: #ff8b7a;
}

@media (max-width: 768px) {
  .chat-shell {
    grid-template-columns: 1fr;
    min-height: calc(100vh - 230px);
    max-height: none;
  }

  .conv-pane {
    border-right: none;
  }

  .mobile-hidden {
    display: none;
  }

  .msg-row {
    max-width: 94%;
  }
}
</style>
